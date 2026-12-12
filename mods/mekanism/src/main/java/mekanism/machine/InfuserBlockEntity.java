package mekanism.machine;

import com.mojang.serialization.Codec;
import java.util.ArrayList;
import java.util.List;
import mekanism.Mekanism;
import mekanism.api.chemical.Chemical;
import mekanism.api.chemical.ChemicalResource;
import mekanism.api.chemical.ChemicalStack;
import mekanism.menu.InfuserMenu;
import mekanism.recipe.InfusingRecipe;
import mekanism.recipe.MekRecipes;
import mekanism.transfer.ChemicalStorage;
import mekanism.transfer.ChemicalTank;
import mekanism.transfer.EnergyBuffer;
import net.fabricmc.fabric.api.menu.v1.ExtendedMenuProvider;
import net.fabricmc.fabric.api.transfer.v1.context.ContainerItemContext;
import net.fabricmc.fabric.api.transfer.v1.item.ItemStorage;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.fabricmc.fabric.api.transfer.v1.item.base.SingleItemStorage;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.fabricmc.fabric.api.transfer.v1.storage.StorageUtil;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponentGetter;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemContainerContents;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import team.reborn.energy.api.EnergyStorage;

import static mekanism.machine.SideConfig.*;

public final class InfuserBlockEntity extends MachineInventory implements ExtendedMenuProvider<InfuserMenu.OpenData> {
    private static final int REAGENT = 0, MATERIAL = 1, RESULT = 2, POWER = 3;
    public static final int TICKS = 200, TANK_CAPACITY = 1_000;
    private static final int[] NO_SLOTS = {}, MATERIAL_SLOT = {MATERIAL}, RESULT_SLOT = {RESULT},
            EXTRA_SLOT = {REAGENT}, ENERGY_SLOT = {POWER}, IO_SLOTS = {MATERIAL, RESULT},
            ALL_SLOTS = {REAGENT, MATERIAL, RESULT, POWER};

    private final SideConfig sides = new SideConfig();
    private final EnergyBuffer buffer = new EnergyBuffer(() -> (long) TICKS * Mekanism.energyPerTick(), this::setChanged);
    private final ChemicalTank tank = new ChemicalTank(TANK_CAPACITY, this::acceptsChemical, this::setChanged);
    private final Storage<ChemicalResource> internalTank = tank.port(() -> true, () -> false);
    private final EnergyStorage internalEnergy = buffer.input(() -> true);
    private int progress;
    private Identifier currentRecipe;
    private float experience;
    private boolean eject;
    private int ejectDelay;
    private int redstoneMode;

    public InfuserBlockEntity(BlockPos pos, BlockState state) {
        super(Mekanism.INFUSER_TYPE, pos, state, 4);
    }

    public int progress() { return progress; }
    public long energy() { return buffer.amount(); }
    public int chemicalAmount() { return tank.contents().amount(); }

    private int mode(int channel, Direction side) {
        return isRemoved() ? OFF : sides.mode(channel, getBlockState().getValue(InfuserBlock.FACING), side);
    }

    public EnergyStorage power(Direction side) {
        return mode(ENERGY, side) == OFF ? null : buffer.input(() -> mode(ENERGY, side) == INPUT);
    }

    public Storage<ChemicalResource> chemicals(Direction side) {
        if (mode(CHEMICAL, side) == OFF) return null;
        return tank.port(() -> (mode(CHEMICAL, side) & INPUT) != 0, () -> (mode(CHEMICAL, side) & OUTPUT) != 0);
    }

    private boolean acceptsChemical(ChemicalResource chemical) {
        return acceptsChemical(getItem(MATERIAL), tank.contents(), chemical);
    }

    private boolean acceptsChemical(ItemStack material, ChemicalStack stored, ChemicalResource chemical) {
        return level != null && !chemical.isEmpty() && (stored.isEmpty() || stored.resource().equals(chemical))
                && MekRecipes.accepts(level, material, chemical);
    }

    @Override public int[] getSlotsForFace(Direction side) {
        if (side == null) return ALL_SLOTS;
        return switch (mode(ITEM, side)) {
            case INPUT -> MATERIAL_SLOT;
            case OUTPUT -> RESULT_SLOT;
            case BOTH -> IO_SLOTS;
            case BATTERY -> ENERGY_SLOT;
            case EXTRA -> EXTRA_SLOT;
            default -> NO_SLOTS;
        };
    }

    @Override public boolean canPlaceItem(int slot, ItemStack stack) {
        return acceptsSlot(slot, stack, getItem(MATERIAL), tank.contents());
    }

    // У клиента нет инвентаря блока. Меню передаёт сюда синхронизированные слоты и бак.
    public boolean acceptsSlot(int slot, ItemStack stack, ItemStack material, ChemicalStack stored) {
        if (level == null || stack.isEmpty() || isRemoved()) return false;
        return switch (slot) {
            case MATERIAL -> MekRecipes.accepts(level, stack, stored.resource());
            case REAGENT -> {
                if (stored.amount() >= TANK_CAPACITY) yield false;
                var conversion = MekRecipes.chemical(level, stack);
                if (conversion != null && acceptsChemical(material, stored, conversion.output().resource())) yield true;
                var contents = ContainerItemContext.withConstant(stack).find(ChemicalStorage.ITEM);
                yield contents != null && StorageUtil.findStoredResource(contents,
                        chemical -> acceptsChemical(material, stored, chemical)) != null;
            }
            case POWER -> MekRecipes.energy(level, stack) != null || canDischarge(stack);
            default -> false;
        };
    }

    // Аккумулятор может требовать обмена предмета для разрядки. Пробуем на копии и откатываем.
    private static boolean canDischarge(ItemStack stack) {
        var copy = new SingleItemStorage() {
            @Override protected long getCapacity(ItemVariant variant) { return 1; }
        };
        copy.variant = ItemVariant.of(stack);
        copy.amount = 1;
        var source = ContainerItemContext.ofSingleSlot(copy).find(EnergyStorage.ITEM);
        if (source == null || !source.supportsExtraction()) return false;
        try (var tx = Transaction.openNested(Transaction.getCurrentUnsafe())) {
            return source.extract(Integer.MAX_VALUE, tx) > 0;
        }
    }

    @Override public boolean canPlaceItemThroughFace(int slot, ItemStack stack, Direction side) {
        int mode = mode(ITEM, side);
        boolean open = side == null || switch (slot) {
            case MATERIAL -> mode == INPUT || mode == BOTH;
            case POWER -> mode == BATTERY;
            case REAGENT -> mode == EXTRA;
            default -> false;
        };
        return open && canPlaceItem(slot, stack);
    }

    @Override public boolean canTakeItemThroughFace(int slot, ItemStack stack, Direction side) {
        if (isRemoved()) return false;
        int mode = mode(ITEM, side);
        return switch (slot) {
            case RESULT -> mode == OUTPUT || mode == BOTH;
            case REAGENT -> (side == null || mode == EXTRA) && !canPlaceItem(slot, stack);
            case POWER -> (side == null || mode == BATTERY) && !canPlaceItem(slot, stack);
            default -> false;
        };
    }

    public static void tick(Level level, BlockPos pos, BlockState state, InfuserBlockEntity machine) {
        machine.fillEnergy();
        machine.fillTank();
        boolean running = machine.process();
        if (state.getValue(InfuserBlock.ACTIVE) != running) {
            level.setBlock(pos, state.setValue(InfuserBlock.ACTIVE, running), Block.UPDATE_CLIENTS);
        }
        if (machine.eject) {
            if (machine.ejectDelay > 0) machine.ejectDelay--;
            else {
                if (!machine.getItem(RESULT).isEmpty()) machine.ejectOutput();
                machine.ejectDelay = 10;
            }
        }
    }

    private void fillEnergy() {
        var stack = getItem(POWER);
        int room = buffer.room();
        if (room == 0 || stack.isEmpty()) return;
        var source = internalContext(POWER).find(EnergyStorage.ITEM);
        if (source != null) {
            try (var tx = Transaction.openOuter()) {
                long extracted = source.extract(room, tx);
                if (extracted > 0 && internalEnergy.insert(extracted, tx) == extracted) {
                    tx.commit();
                    return;
                }
            }
        }
        var recipe = MekRecipes.energy(level, stack);
        // Пыль редстоуна даёт 10 000 FE. Конверсия целиком должна помещаться в накопитель.
        if (recipe == null || stack.getCount() < recipe.itemCount() || room < recipe.output()) return;
        try (var tx = Transaction.openOuter()) {
            if (internalEnergy.insert(recipe.output(), tx) == recipe.output()) {
                stack.shrink(recipe.itemCount());
                tx.commit();
            }
        }
    }

    private void fillTank() {
        var stack = getItem(REAGENT);
        if (stack.isEmpty() || tank.room() == 0) return;
        var source = internalContext(REAGENT).find(ChemicalStorage.ITEM);
        if (source != null && StorageUtil.move(source, internalTank, this::acceptsChemical, tank.room(), null) > 0) return;
        var recipe = MekRecipes.chemical(level, stack);
        if (recipe == null || stack.getCount() < recipe.itemCount()) return;
        ChemicalStack product = recipe.output();
        try (var tx = Transaction.openOuter()) {
            if (internalTank.insert(product.resource(), product.amount(), tx) == product.amount()) {
                stack.shrink(recipe.itemCount());
                tx.commit();
            }
        }
    }

    private void resetProgress() {
        currentRecipe = null;
        progress = 0;
        setChanged();
    }

    // Только при потактовом расходе пауза из-за нехватки химии сохраняет прогресс.
    private boolean waitingForChemical(ItemStack input) {
        if (currentRecipe == null || !(level instanceof ServerLevel server)) return false;
        var active = server.recipeAccess().byKey(ResourceKey.create(Registries.RECIPE, currentRecipe)).orElse(null);
        return active != null && active.value() instanceof InfusingRecipe recipe && recipe.perTickUsage()
                && input.getCount() >= recipe.itemCount() && recipe.input().ingredient().test(input)
                && (tank.contents().isEmpty() || recipe.chemicalInput().ingredient().contains(tank.resource().typeHolder()));
    }

    private boolean process() {
        ItemStack input = getItem(MATERIAL);
        var found = MekRecipes.infusing(level, input, tank.contents());
        if (found == null) {
            if (progress != 0 && !waitingForChemical(input)) resetProgress();
            return false;
        }
        Identifier id = found.id().identifier();
        if (progress > 0 && !id.equals(currentRecipe)) resetProgress();
        var recipe = found.value();
        if (redstoneMode != 0 && level.hasNeighborSignal(worldPosition) != (redstoneMode == 1)) return false;
        ItemStack output = getItem(RESULT);
        ItemStack product = recipe.output().create();
        if ((!output.isEmpty() && !ItemStack.isSameItemSameComponents(output, product))
                || getMaxStackSize(product) - output.getCount() < product.getCount()) return false;
        if (!buffer.consume(Mekanism.energyPerTick())) return false;
        currentRecipe = id;
        progress++;
        if (recipe.perTickUsage() || progress == TICKS) tank.consume(recipe.chemicalAmount());
        if (progress == TICKS) {
            input.shrink(recipe.itemCount());
            if (output.isEmpty()) inventory.set(RESULT, product);
            else output.grow(product.getCount());
            experience += recipe.experience();
            resetProgress();
        } else {
            setChanged();
        }
        return true;
    }

    public void awardExperience(Player player) {
        if (experience > 0 && level instanceof ServerLevel server) {
            int amount = (int) experience;
            if (server.getRandom().nextFloat() < experience - amount) amount++;
            experience = 0;
            setChanged();
            if (amount > 0) ExperienceOrb.award(server, player.position(), amount);
        }
    }

    private void ejectOutput() {
        for (Direction side : Direction.values()) {
            int mode = mode(ITEM, side);
            if (mode != OUTPUT && mode != BOTH) continue;
            BlockPos neighbor = worldPosition.relative(side);
            if (!level.isLoaded(neighbor)) continue;
            var target = ItemStorage.SIDED.find(level, neighbor, side.getOpposite());
            if (target == null) continue;
            StorageUtil.move(items(side), target, variant -> true, getItem(RESULT).getCount(), null);
            if (getItem(RESULT).isEmpty()) break;
        }
    }

    private List<Integer> settings() {
        var list = new ArrayList<>(sides.save());
        list.add(eject ? 1 : 0);
        list.add(redstoneMode);
        return List.copyOf(list);
    }

    private void readSettings(List<Integer> saved) {
        if (saved.size() == 20) {
            sides.restore(saved.subList(0, 18));
            eject = saved.get(18) == 1;
            redstoneMode = Math.clamp(saved.get(19), 0, 2);
        }
    }

    @Override protected void saveAdditional(ValueOutput out) {
        super.saveAdditional(out);
        ContainerHelper.saveAllItems(out, inventory);
        out.putLong("energy", energy());
        out.store("chemical", ChemicalStack.OPTIONAL_CODEC, tank.contents());
        out.store("sides", Codec.INT.listOf(), settings());
        out.putInt("progress", progress);
        out.storeNullable("recipe", Identifier.CODEC, currentRecipe);
        out.putFloat("experience", experience);
    }

    @Override protected void loadAdditional(ValueInput in) {
        super.loadAdditional(in);
        inventory.clear();
        ContainerHelper.loadAllItems(in, inventory);
        buffer.restore(in.getLongOr("energy", 0));
        tank.restore(in.read("chemical", ChemicalStack.OPTIONAL_CODEC)
                .filter(stack -> stack.amount() <= TANK_CAPACITY).orElse(ChemicalStack.EMPTY));
        in.read("sides", Codec.INT.listOf()).ifPresent(this::readSettings);
        currentRecipe = in.read("recipe", Identifier.CODEC).orElse(null);
        progress = currentRecipe == null ? 0 : Math.clamp(in.getIntOr("progress", 0), 0, TICKS - 1);
        experience = in.getFloatOr("experience", 0);
    }

    // Как в таблице лута оригинала, при добыче переносим запасы и конфигурацию, без прогресса.
    @Override protected void collectImplicitComponents(DataComponentMap.Builder out) {
        super.collectImplicitComponents(out);
        if (!isEmpty()) out.set(DataComponents.CONTAINER, ItemContainerContents.fromItems(inventory));
        if (energy() > 0) out.set(Mekanism.ENERGY, energy());
        if (chemicalAmount() > 0) out.set(Mekanism.CHEMICALS, tank.contents());
        out.set(Mekanism.SIDE_CONFIG, settings());
    }

    @Override protected void applyImplicitComponents(DataComponentGetter in) {
        super.applyImplicitComponents(in);
        in.getOrDefault(DataComponents.CONTAINER, ItemContainerContents.EMPTY).copyInto(inventory);
        buffer.restore(in.getOrDefault(Mekanism.ENERGY, 0L));
        var stored = in.getOrDefault(Mekanism.CHEMICALS, ChemicalStack.EMPTY);
        tank.restore(stored.amount() <= TANK_CAPACITY ? stored : ChemicalStack.EMPTY);
        readSettings(in.getOrDefault(Mekanism.SIDE_CONFIG, List.of()));
    }

    @Override public void preRemoveSideEffects(BlockPos pos, BlockState state) {
        // Базовый Container выбрасывает слоты повторно, они уже включены в предмет машины.
        if (level != null) level.updateNeighbourForOutputSignal(pos, state.getBlock());
    }

    @Override public Component getDisplayName() {
        return Component.translatable("block.mekanism.metallurgic_infuser");
    }

    @Override public InfuserMenu.OpenData getScreenOpeningData(ServerPlayer player) {
        return new InfuserMenu.OpenData(worldPosition);
    }

    @Override public InfuserMenu createMenu(int window, Inventory inventory, Player player) {
        return stillValid(player) ? new InfuserMenu(window, inventory, this) : null;
    }

    public boolean handleButton(int button) {
        if (isRemoved() || level == null || level.isClientSide()) return false;
        if (button >= 0 && button < 18) {
            sides.cycle(button);
            level.updateNeighborsAt(worldPosition, getBlockState().getBlock(), null);
        } else if (button == InfuserMenu.DUMP) {
            tank.restore(ChemicalStack.EMPTY);
            resetProgress();
        } else if (button == InfuserMenu.EJECT) {
            eject = !eject;
        } else if (button == InfuserMenu.REDSTONE) {
            redstoneMode = (redstoneMode + 1) % 3;
        } else {
            return false;
        }
        setChanged();
        return true;
    }

    // Vanilla передаёт значения ContainerData по 16 бит. Максимальная ёмкость — 200 × Integer.MAX_VALUE.
    public ContainerData data() {
        return new ContainerData() {
            @Override public int getCount() { return InfuserMenu.DATA_COUNT; }
            @Override public void set(int index, int value) { /* Сервер остаётся источником данных. */ }
            @Override public int get(int i) {
                if (i >= 4 && i < 22) return sides.get(i - 4);
                return switch (i) {
                    case 0 -> (int) (energy() & 65535);
                    case 1 -> progress;
                    case 2 -> chemicalAmount();
                    case 3 -> tank.contents().isEmpty() ? -1 :
                            level.registryAccess().lookupOrThrow(Chemical.KEY).getId(tank.resource().typeHolder().value());
                    case 22 -> eject ? 1 : 0;
                    case 23 -> redstoneMode;
                    case 24 -> (int) (buffer.capacity() & 65535);
                    case 25 -> (int) (buffer.capacity() >>> 16) & 65535;
                    case 26 -> (int) (energy() >>> 16) & 65535;
                    case 27 -> (int) (buffer.capacity() >>> 32);
                    case 28 -> (int) (energy() >>> 32);
                    default -> throw new IndexOutOfBoundsException(i);
                };
            }
        };
    }
}
