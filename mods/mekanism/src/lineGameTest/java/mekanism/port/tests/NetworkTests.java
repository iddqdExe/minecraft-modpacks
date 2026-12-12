package mekanism.port.tests;

import com.mojang.authlib.GameProfile;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.UUID;
import mekanism.api.RelativeSide;
import mekanism.common.block.BlockMekanism;
import mekanism.common.block.states.IStateFluidLoggable;
import mekanism.common.capabilities.Capabilities;
import mekanism.common.content.transporter.SorterItemStackFilter;
import mekanism.common.lib.transmitter.ConnectionType;
import mekanism.common.network.MekClickType;
import mekanism.common.network.to_server.configuration_update.PacketBatchConfiguration;
import mekanism.common.network.to_server.configuration_update.PacketSideData;
import mekanism.common.registries.MekanismContainerTypes;
import mekanism.common.tile.TileEntityBoundingBlock;
import mekanism.common.tile.TileEntityChemicalTank;
import mekanism.common.tile.TileEntityEnergyCube;
import mekanism.common.tile.TileEntityFluidTank;
import mekanism.common.tile.TileEntityLogisticalSorter;
import mekanism.common.tile.machine.TileEntityElectricPump;
import mekanism.common.tile.machine.TileEntityMetallurgicInfuser;
import mekanism.common.tile.machine.TileEntitySolarNeutronActivator;
import mekanism.common.tile.transmitter.TileEntityMechanicalPipe;
import mekanism.common.tile.transmitter.TileEntityPressurizedTube;
import mekanism.common.tile.transmitter.TileEntityUniversalCable;
import mekanism.port.neo.capabilities.BlockCapabilityCache;
import mekanism.port.neo.network.handling.IPayloadContext;
import mekanism.port.neo.transfer.item.ItemResource;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidStorage;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.fabricmc.fabric.api.transfer.v1.item.ItemStorage;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ClientInformation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ExplosionDamageCalculator;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BarrelBlockEntity;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.phys.Vec3;

import static mekanism.common.lib.transmitter.TransmissionType.CHEMICAL;
import static mekanism.common.lib.transmitter.TransmissionType.ENERGY;
import static mekanism.common.registries.MekanismBlocks.*;
import static mekanism.common.tile.component.config.DataType.*;
import static mekanism.port.tests.Rig.*;
import static net.minecraft.core.Direction.*;

public class NetworkTests {
    @GameTest(structure = ROOM, maxTicks = 130)
    public void cableSplitRejoinAndFairDistribution(GameTestHelper test) {
        var source = place(test, A, BASIC_ENERGY_CUBE.value(), TileEntityEnergyCube.class);
        var sink = place(test, A.east(6), BASIC_ENERGY_CUBE.value(), TileEntityEnergyCube.class);
        var other = place(test, A.east(5).south(), BASIC_ENERGY_CUBE.value(), TileEntityEnergyCube.class);
        side(source, ENERGY, WEST, INPUT);
        eject(source, ENERGY, EAST, OUTPUT);
        side(sink, ENERGY, WEST, INPUT);
        side(other, ENERGY, NORTH, INPUT);
        var cable = BASIC_UNIVERSAL_CABLE.value();
        for (int i : new int[]{1, 2, 4, 5}) test.setBlock(A.east(i), cable);
        var first = test.getBlockEntity(A.east(), TileEntityUniversalCable.class).getTransmitter();
        var last = test.getBlockEntity(A.east(5), TileEntityUniversalCable.class).getTransmitter();
        var middle = A.east(3);
        test.startSequence().thenExecuteAfter(6, () -> {
            test.assertTrue(first.getTransmitterNetworkNN() != last.getTransmitterNetworkNN(), "Зазор замкнул цепь");
            watch(test, middle);
            test.setBlock(middle, cable);
        }).thenExecuteAfter(5, () -> {
            var net = first.getTransmitterNetworkNN();
            test.assertTrue(net == last.getTransmitterNetworkNN() && net.transmittersSize() == 5, "Слияние кабелей");
            test.assertValueEqual(40_000L, net.getCapacity(), "Ёмкость пяти кабелей");
            int merge = stopWatching(test);
            System.out.println("Mekanism neighbor updates on merge=" + merge);
            test.assertTrue(merge == 6, "Каскад обновлений при соединении " + merge);
            watch(test, middle);
            test.setBlock(middle, Blocks.AIR);
        }).thenExecuteAfter(5, () -> {
            test.assertTrue(first.getTransmitterNetworkNN() != last.getTransmitterNetworkNN(), "Разрыв не разделил сеть");
            test.assertValueEqual(2, last.getTransmitterNetworkNN().transmittersSize(), "Длина отделённой ветви");
            int split = stopWatching(test);
            System.out.println("Mekanism neighbor updates on split=" + split);
            test.assertTrue(split == 6, "Каскад при разрыве " + split);
            watch(test, middle);
        }).thenExecuteAfter(6, () -> {
            test.assertValueEqual(0, stopWatching(test), "Стабильная сеть обновляет соседей");
            test.setBlock(middle, cable);
        }).thenExecuteAfter(5, () -> {
            test.assertTrue(first.getTransmitterNetworkNN() == last.getTransmitterNetworkNN(), "Восстановление сети");
            charge(test, A, WEST, 3_000);
        }).thenExecuteAfter(1, () -> {
            test.assertValueEqual(2_500L, source.energyContainer().getAmountAsLong(), "Базовая выдача 500 FE/тик");
        }).thenExecuteAfter(9, () -> {
            test.assertValueEqual(0L, source.energyContainer().getAmountAsLong(), "Опустошение источника");
            test.assertValueEqual(0L, first.getTransmitterNetworkNN().getBuffer(), "Остаток в кабелях");
            test.assertValueEqual(1_500L, sink.energyContainer().getAmountAsLong(), "Первый получатель");
            test.assertValueEqual(1_500L, other.energyContainer().getAmountAsLong(), "Второй получатель");
            side(sink, ENERGY, WEST, NONE);
            charge(test, A, WEST, 500);
        }).thenExecuteAfter(5, () -> {
            test.assertValueEqual(1_500L, sink.energyContainer().getAmountAsLong(), "Запрет входа");
            test.assertValueEqual(2_000L, other.energyContainer().getAmountAsLong(), "Перераспределение");
        }).thenSucceed();
    }

    @GameTest(structure = ROOM, maxTicks = 80)
    public void mechanicalPipesConserveDroplets(GameTestHelper test) {
        var source = place(test, A, BASIC_FLUID_TANK.value(), TileEntityFluidTank.class);
        var sink = place(test, A.east(4), BASIC_FLUID_TANK.value(), TileEntityFluidTank.class);
        for (int i = 1; i <= 3; i++) test.setBlock(A.east(i), BASIC_MECHANICAL_PIPE.value());
        var pipe = test.getBlockEntity(A.east(), TileEntityMechanicalPipe.class).getTransmitter();
        pull(test, A.east(), WEST);
        test.startSequence().thenExecuteAfter(6, () -> {
            test.assertValueEqual(6_000L, pipe.getTransmitterNetworkNN().getCapacity(), "Ёмкость труб");
            var inlet = FluidStorage.SIDED.find(test.getLevel(), test.absolutePos(A), UP);
            fill(test, inlet, FluidVariant.of(Fluids.WATER), 81_000);
        }).thenExecuteAfter(1, () -> {
            test.assertValueEqual(750L, source.fluidTank.amountAsLong(), "Базовый забор 250 mB/тик");
        }).thenExecuteAfter(7, () -> {
            test.assertValueEqual(1_000L, sink.fluidTank.amountAsLong(), "Доставка ведра воды");
            test.assertTrue(source.fluidTank.isEmpty() && pipe.getTransmitterNetworkNN().getBuffer().isEmpty(), "Дублирование воды");
            test.assertTrue(sink.fluidTank.resource().is(Fluids.WATER), "Тип жидкости");
        }).thenSucceed();
    }

    @GameTest(structure = ROOM, maxTicks = 80)
    public void pressurizedTubesPreserveTypeAndRate(GameTestHelper test) {
        var source = place(test, A, BASIC_CHEMICAL_TANK.value(), TileEntityChemicalTank.class);
        var sink = place(test, A.east(4), BASIC_CHEMICAL_TANK.value(), TileEntityChemicalTank.class);
        var oxygen = chemical(test, "oxygen");
        side(source, CHEMICAL, WEST, INPUT);
        side(source, CHEMICAL, EAST, OUTPUT);
        source.getConfig().getConfig(CHEMICAL).setEjecting(false);
        side(sink, CHEMICAL, WEST, INPUT);
        for (int i = 1; i <= 3; i++) test.setBlock(A.east(i), BASIC_PRESSURIZED_TUBE.value());
        var tube = test.getBlockEntity(A.east(), TileEntityPressurizedTube.class).getTransmitter();
        pull(test, A.east(), WEST);
        test.startSequence().thenExecuteAfter(6, () -> {
            test.assertValueEqual(12_000L, tube.getTransmitterNetworkNN().getCapacity(), "Ёмкость газовых труб");
            fill(test, chemicals(test, A, WEST), oxygen, 2_500);
        }).thenExecuteAfter(1, () -> {
            test.assertValueEqual(1_750L, source.getChemicalTank().amountAsLong(), "Базовый забор 750/тик");
        }).thenExecuteAfter(7, () -> {
            test.assertValueEqual(2_500L, sink.getChemicalTank().amountAsLong(), "Передача кислорода");
            test.assertTrue(source.getChemicalTank().isEmpty() && tube.getTransmitterNetworkNN().getBuffer().isEmpty(), "Дублирование газа");
            test.assertValueEqual(oxygen, sink.getChemicalTank().resource(), "Тип газа");
        }).thenSucceed();
    }

    @GameTest(structure = ROOM, maxTicks = 100)
    public void pumpFillsRealPipes(GameTestHelper test) {
        checkPump(test, true);
    }

    @GameTest(structure = ROOM, environment = "mekanism_gametest:finite_water", maxTicks = 100)
    public void pumpDrainsFiniteSource(GameTestHelper test) {
        checkPump(test, false);
    }

    private static void checkPump(GameTestHelper test, boolean renewable) {
        test.assertValueEqual(test.getLevel().getGameRules().get(GameRules.WATER_SOURCE_CONVERSION), renewable, "Режим воды");
        var pump = place(test, A, ELECTRIC_PUMP.value(), TileEntityElectricPump.class);
        var sink = place(test, A.above().east(3), BASIC_FLUID_TANK.value(), TileEntityFluidTank.class);
        for (int i = 0; i < 3; i++) test.setBlock(A.above().east(i), BASIC_MECHANICAL_PIPE.value());
        test.setBlock(A.below(), Blocks.WATER);
        test.assertTrue(FluidStorage.SIDED.find(test.getLevel(), test.absolutePos(A), UP) != null, "Нет выхода насоса");
        test.assertTrue(FluidStorage.SIDED.find(test.getLevel(), test.absolutePos(A), WEST) == null, "Лишний выход насоса");
        test.assertValueEqual(19, pump.getTicksRequired(), "Длительность цикла насоса");
        charge(test, A, SOUTH, pump.energyContainer().getEnergyPerTick());
        var pipe = test.getBlockEntity(A.above(), TileEntityMechanicalPipe.class).getTransmitter();
        java.util.function.LongSupplier total = () -> pump.fluidTank.amountAsLong() + sink.fluidTank.amountAsLong()
                + pipe.getTransmitterNetworkNN().getBuffer().amount();
        test.startSequence().thenExecuteAfter(18, () -> {
            test.assertValueEqual(pump.operatingTicks, 18, "Тик перед добычей");
            test.assertValueEqual(total.getAsLong(), 0L, "Преждевременная добыча воды");
            test.assertTrue(test.getBlockState(A.below()).getFluidState().isSource(), "Исчез источник до добычи");
        }).thenExecuteAfter(1, () -> {
            test.assertValueEqual(pump.operatingTicks, 0, "Окончание цикла на 19-м тике");
            test.assertValueEqual(total.getAsLong(), 1_000L, "Добыча ровно на 19-м тике");
            var source = test.getBlockState(A.below());
            test.assertTrue(renewable ? source.getFluidState().isSource() : source.isAir(), "Состояние источника после добычи");
        }).thenWaitUntil(() -> {
            test.assertValueEqual(sink.fluidTank.amountAsLong(), 1_000L, "Ведро из насоса");
            test.assertValueEqual(total.getAsLong(), 1_000L, "Остаток в сети после доставки");
            test.assertTrue(pump.fluidTank.isEmpty() && pump.energyContainer().isEmpty(), "Остаток в насосе");
        }).thenSucceed();
    }

    @GameTest(structure = ROOM, maxTicks = 180)
    public void sorterSendsOnlyFilteredItems(GameTestHelper test) {
        var pos = A.south(4);
        var sorter = place(test, pos, LOGISTICAL_SORTER.value(), TileEntityLogisticalSorter.class);
        var source = pos.south();
        var target = pos.north(4);
        test.assertValueEqual(NORTH, sorter.getDirection(), "Направление сортировщика");
        test.setBlock(source, Blocks.BARREL);
        test.setBlock(target, Blocks.BARREL);
        for (int i = 1; i < 4; i++) test.setBlock(pos.north(i), BASIC_LOGISTICAL_TRANSPORTER.value());
        var filter = new SorterItemStackFilter();
        filter.setItemType(ItemResource.of(Items.IRON_ORE));
        test.assertTrue(sorter.getFilterManager().addFilter(filter), "Фильтр железной руды");
        var input = ItemStorage.SIDED.find(test.getLevel(), test.absolutePos(source), UP);
        fill(test, input, ItemVariant.of(Items.DIRT), 7);
        fill(test, input, ItemVariant.of(Items.IRON_ORE), 3);
        var start = test.getBlockEntity(source, BarrelBlockEntity.class);
        var end = test.getBlockEntity(target, BarrelBlockEntity.class);
        test.startSequence().thenWaitUntil(() -> test.assertValueEqual(3, end.countItem(Items.IRON_ORE), "Доставка руды"))
                .thenExecute(() -> {
                    test.assertValueEqual(7, start.countItem(Items.DIRT), "Фильтр пропустил землю");
                    test.assertTrue(end.countItem(Items.DIRT) == 0 && start.countItem(Items.IRON_ORE) == 0, "Дублирование предметов");
                }).thenSucceed();
    }

    @GameTest(structure = ROOM)
    public void boundingBlockTracksMainAndSides(GameTestHelper test) {
        var tile = place(test, A, SOLAR_NEUTRON_ACTIVATOR.value(), TileEntitySolarNeutronActivator.class);
        var world = test.getLevel();
        var pos = test.absolutePos(A);
        var block = tile.getBlockState().getBlock();
        block.setPlacedBy(world, pos, tile.getBlockState(), null, new ItemStack(block));
        var top = test.getBlockEntity(A.above(), TileEntityBoundingBlock.class);
        test.assertTrue(top.getMainTile() == tile && pos.equals(top.getMainPos()), "Связь верхнего блока");
        var state = top.getBlockState();
        var resistance = new ExplosionDamageCalculator().getBlockExplosionResistance(null, world, pos.above(), state, state.getFluidState());
        test.assertValueEqual(block.getExplosionResistance(), resistance.orElseThrow(), "Сопротивление верхнего блока");
        side(tile, CHEMICAL, WEST, INPUT);
        var cache = BlockCapabilityCache.create(Capabilities.CHEMICAL.block(), world, pos.above(), WEST);
        // IBoundingBlock у активатора запрещает передачу газа через верх, но проксирует карту настройки.
        var card = BlockCapabilityCache.create(Capabilities.CONFIG_CARD, world, pos.above(), null);
        test.assertTrue(card.getCapability() != null, "Верхний блок не проксирует карту настройки");
        test.assertTrue(Capabilities.CHEMICAL.block().getCapability(world, pos, WEST) != null, "Нет основного входа");
        test.assertTrue(cache.getCapability() == null, "Верхний блок открыл доступ к химикатам");
        side(tile, CHEMICAL, WEST, NONE);
        test.assertTrue(Capabilities.CHEMICAL.block().getCapability(world, pos, WEST) == null, "Сторона не отключилась");
        test.setBlock(A, Blocks.AIR);
        test.assertTrue(world.getBlockState(pos.above()).isAir() && cache.getCapability() == null && card.getCapability() == null, "После разбора остался прокси");
        test.succeed();
    }

    @GameTest(structure = ROOM, maxTicks = 80)
    public void universalCableChargesPowahCell(GameTestHelper test) {
        var cube = place(test, A, BASIC_ENERGY_CUBE.value(), TileEntityEnergyCube.class);
        side(cube, ENERGY, WEST, INPUT);
        eject(cube, ENERGY, EAST, OUTPUT);
        test.setBlock(A.east(), BASIC_UNIVERSAL_CABLE.value());
        // По умолчанию ячейка Powah в том же тике отдаёт заряд обратно в кабель.
        var cable = test.getBlockEntity(A.east(), TileEntityUniversalCable.class).getTransmitter();
        cable.setConnectionTypeRaw(EAST, ConnectionType.PUSH);
        test.setBlock(A.east(2), BuiltInRegistries.BLOCK.getOptional(Identifier.parse("powah:energy_cell_basic")).orElseThrow());
        test.startSequence().thenExecuteAfter(6, () -> charge(test, A, WEST, 500))
                .thenWaitUntil(() -> {
                    test.assertValueEqual(500L, port(test, A.east(2), WEST).getAmount(), "Энергия ячейки Powah");
                    test.assertTrue(cube.energyContainer().isEmpty(), "Источник сохранил переданную энергию");
                }).thenSucceed();
    }

    private static IPayloadContext openInfuser(GameTestHelper test, TileEntityMetallurgicInfuser tile) {
        var block = METALLURGIC_INFUSER.value();
        var player = (ServerPlayer) test.makeMockServerPlayer(GameType.SURVIVAL);
        var pos = test.absolutePos(A);
        player.setPos(Vec3.atCenterOf(pos.north()));
        var provider = MekanismContainerTypes.METALLURGIC_INFUSER.getProvider(block.getName(), tile, true);
        player.containerMenu = provider.createMenu(5, player.getInventory(), player);
        return new IPayloadContext() {
            @Override public ServerPlayer player() { return player; }
            @Override public void reply(CustomPacketPayload payload) { throw test.assertionException("Лишний ответ"); }
            @Override public void disconnect(Component reason) { throw test.assertionException(reason.getString()); }
        };
    }

    @GameTest(structure = ROOM)
    public void batchResetNotifiesEachNeighborOnce(GameTestHelper test) {
        var tile = place(test, A, METALLURGIC_INFUSER.value(), TileEntityMetallurgicInfuser.class);
        var context = openInfuser(test, tile);
        var pos = test.absolutePos(A);
        var packet = new PacketBatchConfiguration(pos, null, NONE);
        var expected = new HashSet<BlockPos>();
        for (Direction side : Direction.values()) expected.add(pos.relative(side));

        watch(test, A);
        packet.handle(context);
        var updates = stopWatchingPositions(test);
        test.assertValueEqual(updates.size(), 6, "Число уведомлений при очистке всех типов");
        test.assertValueEqual(new HashSet<>(updates), expected, "Адреса соседей");
        for (var type : tile.getConfig().getTransmissions()) {
            for (var side : RelativeSide.VALUES) {
                test.assertValueEqual(tile.getConfig().getConfig(type).getDataType(side), NONE, "Сброс " + type + " " + side);
            }
        }
        watch(test, A);
        packet.handle(context);
        test.assertValueEqual(stopWatching(test), 0, "Уведомления при повторе сброса");
        test.succeed();
    }

    @GameTest(structure = ROOM, maxTicks = 80)
    public void powahRediscoversInputAfterSidePacket(GameTestHelper test) {
        var tile = place(test, A, METALLURGIC_INFUSER.value(), TileEntityMetallurgicInfuser.class);
        var context = openInfuser(test, tile);
        var pos = test.absolutePos(A);
        var east = RelativeSide.fromDirections(tile.getDirection(), EAST);
        var disable = new PacketSideData(pos, MekClickType.SHIFT_LEFT, east, ENERGY);
        var enable = new PacketSideData(pos, MekClickType.LEFT, east, ENERGY);
        disable.handle(context);
        test.setBlock(A.east(2), BuiltInRegistries.BLOCK.getOptional(Identifier.parse("powah:energy_cell_creative")).orElseThrow());
        test.setBlock(A.east(), BuiltInRegistries.BLOCK.getOptional(Identifier.parse("powah:energy_cable_basic")).orElseThrow());
        test.startSequence().thenExecuteAfter(12, () -> {
            test.assertTrue(tile.energyContainer().isEmpty(), "Powah зарядил отключённую сторону");
            watch(test, A);
            disable.handle(context);
            test.assertValueEqual(0, stopWatching(test), "Уведомление без изменения настройки");
            watch(test, A);
            enable.handle(context);
            test.assertValueEqual(INPUT, tile.getConfig().getConfig(ENERGY).getDataType(east), "Включение входа");
        }).thenExecuteAfter(8, () -> {
            int updates = stopWatching(test);
            System.out.println("Mekanism neighbor updates on PacketSideData=" + updates);
            test.assertTrue(!tile.energyContainer().isEmpty(), "Powah не обнаружил включённый вход");
            test.assertValueEqual(1, updates, "Обновление кабеля при включении");
            watch(test, A);
            disable.handle(context);
        }).thenExecuteAfter(5, () -> {
            test.assertValueEqual(1, stopWatching(test), "Обновление кабеля при отключении");
            test.assertValueEqual(NONE, tile.getConfig().getConfig(ENERGY).getDataType(east), "Отключение входа");
        }).thenSucceed();
    }

    @GameTest(structure = ROOM)
    public void machineRotationAndMovement(GameTestHelper test) {
        for (var block : BuiltInRegistries.BLOCK) {
            var state = block.defaultBlockState();
            if (block instanceof BlockMekanism && state.hasBlockEntity()) {
                test.assertValueEqual(PushReaction.IMMOVEABLE, state.getPistonPushReaction(), "Сдвиг " + block);
            }
        }
        for (var block : List.of(CRUSHER.value(), ENRICHMENT_CHAMBER.value(), ENERGIZED_SMELTER.value(), PURIFICATION_CHAMBER.value())) {
            var state = block.defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, NORTH);
            var rotated = state.rotate(Rotation.CLOCKWISE_90);
            test.assertValueEqual(EAST, rotated.getValue(BlockStateProperties.HORIZONTAL_FACING), "Поворот " + block);
            test.assertValueEqual(block.rotate(state, test.getLevel(), test.absolutePos(A), Rotation.CLOCKWISE_90), rotated, "Поворот с контекстом");
        }
        test.succeed();
    }

    @GameTest(structure = ROOM)
    public void bucketSoundUsesOriginalFluid(GameTestHelper test) {
        var world = test.getLevel();
        var cable = BASIC_MECHANICAL_PIPE.value();
        var wet = ((IStateFluidLoggable) cable).setState(cable.defaultBlockState(), Fluids.WATER);
        test.setBlock(A, wet);
        var sounds = new ArrayList<SoundEvent>();
        var player = new ServerPlayer(world.getServer(), world, new GameProfile(UUID.randomUUID(), "bucket-test"), ClientInformation.createDefault()) {
            @Override public void playSound(SoundEvent sound, float volume, float pitch) { sounds.add(sound); }
        };
        player.setPos(Vec3.atCenterOf(test.absolutePos(A.above())));
        player.setXRot(90);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.BUCKET));
        Items.BUCKET.use(world, player, InteractionHand.MAIN_HAND);
        test.assertTrue(world.getFluidState(test.absolutePos(A)).isEmpty(), "Вода осталась в трубе");
        test.assertValueEqual(List.of(SoundEvents.BUCKET_FILL), sounds, "Звук воды при заборе ведром");
        test.succeed();
    }
}
