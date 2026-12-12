package mekanism.gametest;

import java.lang.ref.Reference;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import mekanism.api.RelativeSide;
import mekanism.common.registries.MekanismBlocks;
import mekanism.common.tile.base.CapabilityTileEntity;
import mekanism.port.neo.capabilities.BlockCapabilityCache;
import mekanism.common.capabilities.Capabilities;
import mekanism.common.lib.transmitter.TransmissionType;
import mekanism.common.tile.component.config.DataType;
import mekanism.common.tile.interfaces.IRedstoneControl.RedstoneControl;
import mekanism.api.chemical.ChemicalResource;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.fabricmc.fabric.api.transfer.v1.context.ContainerItemContext;
import net.fabricmc.fabric.api.transfer.v1.item.ItemStorage;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.fabricmc.fabric.api.transfer.v1.item.base.SingleItemStorage;
import net.fabricmc.fabric.api.transfer.v1.storage.StorageUtil;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BarrelBlockEntity;
import net.minecraft.world.level.block.entity.HopperBlockEntity;
import net.minecraft.world.level.block.state.properties.AttachFace;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import team.reborn.energy.api.EnergyStorage;

import static mekanism.gametest.InfuserFixture.*;

public class InfuserTransferGameTests {
    private static Identifier powah(String path) {
        return Identifier.fromNamespaceAndPath("powah", path);
    }

    @GameTest(maxTicks = 320)
    public void powahCablePowersWorkingInfuser(GameTestHelper test) {
        var be = place(test);
        prepareAlloy(test);
        test.setBlock(POS.east(2), BuiltInRegistries.BLOCK.getOptional(powah("energy_cell_creative")).orElseThrow());
        test.startSequence()
                .thenExecuteAfter(10, () -> {
                    test.assertValueEqual(0L, energy(be), "Энергия получена через зазор");
                    test.assertValueEqual(0, progress(be), "Старт до подсоединения кабеля");
                    test.setBlock(POS.east(), BuiltInRegistries.BLOCK.getOptional(powah("energy_cable_basic")).orElseThrow());
                })
                .thenWaitUntil(() -> test.assertTrue(energy(be) > 0 && progress(be) > 0, "Нет передачи через кабель Powah"))
                .thenWaitUntil(() -> checkOutput(test, "alloy_infused"))
                .thenSucceed();
    }

    @GameTest(maxTicks = 300)
    public void vanillaHoppersFeedAndExtractOnlyEnabledSlots(GameTestHelper test) {
        var be = place(test);
        insert(test, Direction.DOWN, Items.REDSTONE, 1);
        charge(test, CAPACITY);
        test.setBlock(POS.above(), Blocks.HOPPER);
        test.setBlock(POS.below(), Blocks.HOPPER);
        var top = test.getBlockEntity(POS.above(), HopperBlockEntity.class);
        var bottom = test.getBlockEntity(POS.below(), HopperBlockEntity.class);
        top.setItem(0, new ItemStack(Items.STICK));
        top.setItem(1, new ItemStack(Items.COPPER_INGOT));
        test.startSequence()
                .thenWaitUntil(() -> checkOutput(test, "alloy_infused"))
                .thenExecuteAfter(12, () -> {
                    test.assertValueEqual(1, top.countItem(Items.STICK), "Воронка передала неподходящий предмет");
                    test.assertValueEqual(0, top.countItem(Items.COPPER_INGOT), "Слиток продублирован");
                    test.assertTrue(bottom.isEmpty(), "Извлечение результата через вход реагента");
                    test.assertValueEqual(DataType.EXTRA, side(be, TransmissionType.ITEM, RelativeSide.BOTTOM), "Режим нижней стороны");
                    setSide(be, TransmissionType.ITEM, RelativeSide.BOTTOM, DataType.OUTPUT);
                })
                .thenWaitUntil(() -> test.assertValueEqual(1, bottom.countItem(item("alloy_infused")), "Выдача в воронку"))
                .thenExecute(() -> test.assertTrue(be.getInventorySlots().stream().allMatch(slot -> slot.isEmpty()), "Сплав остался в машине"))
                .thenSucceed();
    }

    @GameTest(maxTicks = 100)
    public void energySlotDrainsPowahBatteryWithoutLoss(GameTestHelper test) {
        var be = place(test);
        var battery = BuiltInRegistries.ITEM.getOptional(powah("battery_basic")).orElseThrow();
        var slot = new SingleItemStorage() {
            @Override
            protected long getCapacity(ItemVariant variant) {
                return 1;
            }
        };
        slot.variant = ItemVariant.of(battery);
        slot.amount = 1;
        var source = ContainerItemContext.ofSingleSlot(slot).find(EnergyStorage.ITEM);
        test.assertTrue(source != null, "Батарея не поддерживает Team Reborn Energy");
        var rear = items(test, Direction.SOUTH);
        long supplied;
        try (var tx = Transaction.openOuter()) {
            test.assertValueEqual(0L, rear.insert(slot.variant, 1, tx), "Сзади принята пустая батарея Powah");
            supplied = source.insert(500, tx);
            test.assertTrue(supplied > 0, "Батарея Powah не заряжается");
            test.assertValueEqual(1L, StorageUtil.move(slot, rear, variant -> true, 1, tx), "Слот питания");
            tx.commit();
        }
        test.startSequence()
                .thenWaitUntil(() -> test.assertValueEqual(supplied, energy(be), "Батарея отдала неверное количество энергии"))
                .thenExecute(() -> {
                    ItemStack stack = getItem(be, POWER);
                    test.assertTrue(stack.getItem() == battery && stack.getCount() == 1, "Потеря батареи");
                    var drained = ContainerItemContext.withConstant(stack).find(EnergyStorage.ITEM);
                    test.assertTrue(drained != null && drained.getAmount() == 0, "Остаток после разрядки");
                    try (var tx = Transaction.openOuter()) {
                        test.assertValueEqual(1L, StorageUtil.move(rear, slot, variant -> true, 1, tx),
                                "Нельзя извлечь разряженную батарею сзади");
                        test.assertValueEqual(0L, rear.insert(slot.variant, 1, tx), "Повторно принята разряженная батарея");
                        tx.commit();
                    }
                    test.assertTrue(getItem(be, POWER).isEmpty(), "После извлечения батарея осталась в машине");
                    test.assertTrue(slot.amount == 1 && slot.variant.matches(stack), "Изменилась извлечённая батарея");
                })
                .thenSucceed();
    }

    @GameTest
    public void nestedAbortRestoresEnergyItemsAndChemicals(GameTestHelper test) {
        var be = place(test);
        var energy = power(test);
        var input = items(test, Direction.UP);
        var chemical = chemicals(test, Direction.UP);
        var redstone = chemical(test, "redstone");
        test.assertValueEqual(CAPACITY, energy.getCapacity(), "Ёмкость базовой машины");
        try (var tx = Transaction.openOuter()) {
            test.assertValueEqual(CAPACITY, energy.insert(Long.MAX_VALUE, tx), "Переполнение при запросе long");
            test.assertValueEqual(0L, energy.extract(1, tx), "Внешнее изъятие энергии у потребителя");
            try (var nested = tx.openNested()) {
                test.assertValueEqual(1L, input.insert(ItemVariant.of(Items.COPPER_INGOT), 1, nested), "Ввод меди");
                test.assertValueEqual(10L, chemical.insert(redstone, 10, nested), "Ввод редстоуна");
                nested.commit();
            }
            tx.abort();
        }
        test.assertValueEqual(0L, energy(be), "Энергия пережила откат");
        test.assertValueEqual(0, chemicalAmount(be), "Химикат пережил откат");
        test.assertTrue(getItem(be, INPUT).isEmpty(), "Медь пережила откат");
        test.succeed();
    }

    @GameTest
    public void sideRulesRejectWrongItemsAndMixedChemicals(GameTestHelper test) {
        var be = place(test);
        var input = chemicals(test, Direction.UP);
        var output = chemicals(test, Direction.WEST);
        var redstone = chemical(test, "redstone");
        var carbon = chemical(test, "carbon");
        try (var tx = Transaction.openOuter()) {
            var copper = ItemVariant.of(Items.COPPER_INGOT);
            test.assertValueEqual(0L, items(test, Direction.WEST).insert(copper, 1, tx), "Вставка в выход");
            test.assertValueEqual(0L, items(test, Direction.DOWN).insert(copper, 1, tx), "Медь вместо реагента");
            test.assertValueEqual(0L, items(test, Direction.UP).insert(ItemVariant.of(Items.STICK), 1, tx), "Неверный вход");
            test.assertValueEqual(0L, output.insert(redstone, 1, tx), "Вставка в выход химикатов");
            test.assertValueEqual(600L, input.insert(redstone, 600, tx), "Приём редстоуна");
            test.assertValueEqual(0L, input.insert(carbon, 1, tx), "Смешивание разных химикатов");
            test.assertValueEqual(400L, input.insert(redstone, 900, tx), "Предел резервуара 1 000");
            test.assertValueEqual(0L, input.extract(redstone, 1, tx), "Изъятие через вход");
            test.assertValueEqual(250L, output.extract(redstone, 250, tx), "Вывод химиката");
            tx.commit();
        }
        test.assertValueEqual(750, chemicalAmount(be), "Материальный баланс резервуара");
        be.dump();
        test.assertTrue(be.infusionTank.isEmpty(), "Команда сброса химикатов");
        test.assertValueEqual(0, chemicalAmount(be), "Сброс не опустошил резервуар");
        test.assertTrue(be.infusionTank.resource() == ChemicalResource.EMPTY, "Опустошённый резервуар сохранил тип");
        test.succeed();
    }

    @GameTest
    public void cachedHandlesRespectDisabledSides(GameTestHelper test) {
        checkBoundingInvalidation(test);
        var be = place(test);
        var level = test.getLevel();
        var pos = test.absolutePos(POS);
        var input = items(test, Direction.UP);
        var energy = power(test);
        var chemical = chemicals(test, Direction.UP);
        var redstone = chemical(test, "redstone");
        setSide(be, TransmissionType.ITEM, RelativeSide.TOP, DataType.NONE);
        setSide(be, TransmissionType.ENERGY, RelativeSide.TOP, DataType.NONE);
        setSide(be, TransmissionType.CHEMICAL, RelativeSide.TOP, DataType.NONE);
        var disabledItems = ItemStorage.SIDED.find(level, pos, Direction.UP);
        test.assertTrue(EnergyStorage.SIDED.find(level, pos, Direction.UP) == null, "На отключённой стороне видно питание");
        test.assertTrue(Capabilities.CHEMICAL.block().getCapability(level, pos, Direction.UP) == null, "На отключённой стороне видны химикаты");
        try (var tx = Transaction.openOuter()) {
            // Fabric по умолчанию оборачивает Container даже при возврате null из нашего провайдера.
            var copper = ItemVariant.of(Items.COPPER_INGOT);
            if (disabledItems != null) {
                test.assertValueEqual(0L, disabledItems.insert(copper, 1, tx), "Обход запрета через Container");
            }
            test.assertValueEqual(0L, input.insert(copper, 1, tx), "Старый доступ к входу");
            test.assertValueEqual(0L, energy.insert(1, tx), "Старый доступ к энергии");
            test.assertValueEqual(0L, chemical.insert(redstone, 1, tx), "Старый доступ к химикатам");
            tx.commit();
        }
        setSide(be, TransmissionType.ITEM, RelativeSide.TOP, DataType.INPUT);
        setSide(be, TransmissionType.ENERGY, RelativeSide.TOP, DataType.INPUT);
        setSide(be, TransmissionType.CHEMICAL, RelativeSide.TOP, DataType.INPUT);
        insert(test, Direction.UP, Items.COPPER_INGOT, 1);
        charge(test, 1);
        try (var tx = Transaction.openOuter()) {
            test.assertValueEqual(1L, chemicals(test, Direction.UP).insert(redstone, 1, tx), "Повторное открытие стороны");
            tx.commit();
        }
        test.succeed();
    }

    private static void checkBoundingInvalidation(GameTestHelper test) {
        var relative = POS.west();
        test.setBlock(relative, MekanismBlocks.SOLAR_NEUTRON_ACTIVATOR.value());
        var tile = test.getBlockEntity(relative, CapabilityTileEntity.class);
        var pos = test.absolutePos(relative);
        var valid = new AtomicBoolean(true);
        var mainCalls = new AtomicInteger();
        var upperCalls = new AtomicInteger();
        var main = BlockCapabilityCache.create(Capabilities.CHEMICAL.block(), test.getLevel(), pos,
                Direction.NORTH, valid::get, mainCalls::incrementAndGet);
        var upper = BlockCapabilityCache.create(Capabilities.CHEMICAL.block(), test.getLevel(), pos.above(),
                Direction.NORTH, valid::get, upperCalls::incrementAndGet);
        main.getCapability();
        upper.getCapability();
        tile.invalidateCapabilitiesFull();
        tile.invalidateCapabilitiesFull();
        test.assertValueEqual(2, mainCalls.get(), "Повторная инвалидация основной позиции без чтения");
        test.assertValueEqual(2, upperCalls.get(), "Инвалидация верхней позиции");
        valid.set(false);
        tile.invalidateCapabilitiesFull();
        valid.set(true);
        tile.invalidateCapabilitiesFull();
        test.assertValueEqual(2, mainCalls.get(), "Недействительный наблюдатель основной позиции");
        test.assertValueEqual(2, upperCalls.get(), "Недействительный наблюдатель верхней позиции");
        Reference.reachabilityFence(main);
        Reference.reachabilityFence(upper);
    }

    @GameTest(maxTicks = 300)
    public void lowRedstoneModePausesWhileLeverIsOn(GameTestHelper test) {
        var be = place(test);
        var lever = POS.east();
        test.setBlock(lever.below(), Blocks.STONE);
        test.setBlock(lever, Blocks.LEVER.defaultBlockState().setValue(BlockStateProperties.ATTACH_FACE, AttachFace.FLOOR));
        setControl(be, RedstoneControl.LOW);
        test.assertValueEqual(RedstoneControl.LOW, control(be), "Выбор режима LOW");
        prepareAlloy(test);
        charge(test, CAPACITY);
        test.startSequence()
                .thenWaitUntil(() -> test.assertValueEqual(40, progress(be), "В режиме LOW нужен старт без сигнала"))
                .thenExecute(() -> test.pullLever(lever))
                .thenExecuteAfter(12, () -> {
                    test.assertValueEqual(40, progress(be), "Рычаг не приостановил операцию");
                    test.assertValueEqual(CAPACITY - 40 * COST_PER_TICK, energy(be), "Затраты в паузе LOW");
                    test.assertValueEqual(10, chemicalAmount(be), "Потеря реагента в паузе LOW");
                    test.pullLever(lever);
                })
                .thenWaitUntil(() -> checkOutput(test, "alloy_infused"))
                .thenExecute(() -> test.assertValueEqual(0L, energy(be), "Затраты после паузы LOW"))
                .thenSucceed();
    }

    @GameTest(maxTicks = 300)
    public void rotatedOutputEjectsIntoBarrelAfterRedstoneSignal(GameTestHelper test) {
        // При взгляде корпуса на восток правая грань машины обращена к северу.
        var be = place(test, Direction.EAST);
        test.setBlock(POS.north(), Blocks.BARREL);
        setEjecting(be, true);
        setControl(be, RedstoneControl.HIGH);
        prepareAlloy(test);
        charge(test, CAPACITY);
        test.startSequence()
                .thenExecuteAfter(15, () -> {
                    test.assertValueEqual(0, progress(be), "В режиме HIGH началась работа без сигнала");
                    test.assertValueEqual(CAPACITY, energy(be), "Потеря энергии при выключенной машине");
                    test.setBlock(POS.south(), Blocks.REDSTONE_BLOCK);
                })
                .thenWaitUntil(() -> {
                    var barrel = test.getBlockEntity(POS.north(), BarrelBlockEntity.class);
                    test.assertValueEqual(1, barrel.countItem(item("alloy_infused")), "Выдача в бочку на повёрнутой машине");
                    test.assertTrue(getItem(be, OUTPUT).isEmpty(), "Сплав остался в выходе после выдачи");
                })
                .thenSucceed();
    }
}
