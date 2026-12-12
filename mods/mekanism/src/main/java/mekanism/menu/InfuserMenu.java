package mekanism.menu;

import mekanism.Mekanism;
import mekanism.api.chemical.Chemical;
import mekanism.api.chemical.ChemicalResource;
import mekanism.api.chemical.ChemicalStack;
import mekanism.machine.InfuserBlockEntity;
import net.fabricmc.fabric.api.menu.v1.ExtendedMenuType;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;

/** Позиция приходит при открытии, содержимое и настройки синхронизируются штатными пакетами контейнера. */
public final class InfuserMenu extends AbstractContainerMenu {
    private static final int MACHINE_SLOTS = 4;
    private static final int HOTBAR_START = MACHINE_SLOTS + 27;
    public static final int DATA_COUNT = 29;
    public static final int DUMP = 18;
    public static final int EJECT = 19;
    public static final int REDSTONE = 20;

    public record OpenData(BlockPos pos) {
        public static final StreamCodec<RegistryFriendlyByteBuf, OpenData> STREAM_CODEC =
                BlockPos.STREAM_CODEC.map(OpenData::new, OpenData::pos).cast();

        public OpenData {
            pos = pos.immutable();
        }
    }

    private final Player viewer;
    private final @Nullable InfuserBlockEntity machine;
    private final ContainerData values;

    public static MenuType<InfuserMenu> createType() {
        return new ExtendedMenuType<>(InfuserMenu::openClient, OpenData.STREAM_CODEC);
    }

    private static InfuserMenu openClient(int id, Inventory inv, OpenData open) {
        var level = inv.player.level();
        var tile = level.isLoaded(open.pos()) ? level.getBlockEntity(open.pos()) : null;
        // Отдельная копия слотов для предсказания кликов. Если блок уже исчез, экран закроется на первом тике.
        return new InfuserMenu(id, inv, tile instanceof InfuserBlockEntity infuser ? infuser : null,
                new SimpleContainer(MACHINE_SLOTS), new SimpleContainerData(DATA_COUNT));
    }

    public InfuserMenu(int id, Inventory inv, InfuserBlockEntity machine) {
        this(id, inv, machine, machine, machine.data());
    }

    private InfuserMenu(int id, Inventory inv, @Nullable InfuserBlockEntity machine, Container items, ContainerData values) {
        super(Mekanism.MENU, id);
        checkContainerSize(items, MACHINE_SLOTS);
        checkContainerDataCount(values, DATA_COUNT);
        viewer = inv.player;
        this.machine = machine;
        this.values = values;
        addMachineSlot(items, 0, 17, 35);
        addMachineSlot(items, 1, 51, 43);
        addMachineSlot(items, 2, 109, 43);
        addMachineSlot(items, 3, 143, 35);
        addStandardInventorySlots(inv, 8, 94);
        addDataSlots(values);
    }

    private void addMachineSlot(Container items, int slotIndex, int x, int y) {
        addSlot(new Slot(items, slotIndex, x, y) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                if (slotIndex == 2 || machine == null) return false;
                if (!viewer.level().isClientSide()) return machine.canPlaceItem(slotIndex, stack);
                return machine.acceptsSlot(slotIndex, stack, items.getItem(1), syncedTank());
            }

            @Override
            public void onTake(Player player, ItemStack stack) {
                super.onTake(player, stack);
                if (slotIndex == 2 && machine != null && !player.level().isClientSide()) {
                    machine.awardExperience(player);
                }
            }
        });
    }

    public int data(int index) {
        return values.get(index);
    }

    public ChemicalStack syncedTank() {
        int amount = data(2);
        if (amount <= 0 || data(3) < 0) return ChemicalStack.EMPTY;
        return viewer.level().registryAccess().lookupOrThrow(Chemical.KEY).get(data(3))
                .map(holder -> ChemicalResource.of(holder).toStack(amount)).orElse(ChemicalStack.EMPTY);
    }

    // Каждое поле DataSlot приходит знаковым short. Составляем полную величину из трёх фрагментов.
    static long joinEnergy(int low, int middle, int high) {
        return (low & 0xFFFFL) | ((middle & 0xFFFFL) << 16) | ((high & 0xFFFFL) << 32);
    }

    public long energy() {
        return joinEnergy(data(0), data(26), data(28));
    }

    public long capacity() {
        return joinEnergy(data(24), data(25), data(27));
    }

    @Override
    public boolean stillValid(Player player) {
        return player == viewer && machine != null && !machine.isRemoved() && machine.getLevel() == player.level()
                && player.level().isLoaded(machine.getBlockPos()) && machine.stillValid(player);
    }

    @Override
    public boolean clickMenuButton(Player player, int button) {
        if (button < 0 || button > REDSTONE || player.level().isClientSide() || player.isSpectator()
                || player.containerMenu != this || !stillValid(player) || machine == null) {
            return false;
        }
        return machine.handleButton(button);
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        if (index < 0 || index >= slots.size() || !stillValid(player)) return ItemStack.EMPTY;
        Slot source = getSlot(index);
        if (!source.hasItem() || !source.mayPickup(player)) return ItemStack.EMPTY;
        ItemStack remaining = source.getItem();
        ItemStack original = remaining.copy();
        if (index < MACHINE_SLOTS) {
            if (!moveItemStackTo(remaining, MACHINE_SLOTS, slots.size(), true)) return ItemStack.EMPTY;
        } else if (!moveIntoMachine(remaining, true) && !moveIntoMachine(remaining, false)) {
            boolean moved = index < HOTBAR_START
                    ? moveItemStackTo(remaining, HOTBAR_START, slots.size(), false)
                    : moveItemStackTo(remaining, MACHINE_SLOTS, HOTBAR_START, false);
            if (!moved) return ItemStack.EMPTY;
        }
        if (remaining.isEmpty()) source.setByPlayer(ItemStack.EMPTY);
        else source.setChanged();
        source.onTake(player, remaining);
        return original;
    }

    private boolean moveIntoMachine(ItemStack stack, boolean occupied) {
        // Как в MekanismContainer, сначала дополняем непустые стеки (редстоун подходит сразу в два слота).
        // При слиянии moveItemStackTo пропускает mayPlace, поэтому проверяем каждый слот заранее.
        boolean moved = false;
        for (int i = 0; i < MACHINE_SLOTS && !stack.isEmpty(); i++) {
            Slot destination = getSlot(i);
            if (destination.hasItem() == occupied && destination.mayPlace(stack)) {
                moved |= moveItemStackTo(stack, i, i + 1, false);
            }
        }
        return moved;
    }
}
