package mekanism.port.testframework;

import mekanism.api.AutomationType;
import mekanism.api.chemical.ChemicalIds;
import mekanism.api.chemical.ChemicalResource;
import mekanism.common.registries.MekanismBlocks;
import mekanism.common.tile.transmitter.TileEntityPressurizedTube;
import mekanism.common.tile.transmitter.TileEntityUniversalCable;
import mekanism.port.neo.common.NeoForge;
import mekanism.port.neo.event.level.ChunkTicketLevelUpdatedEvent;
import mekanism.port.neo.transfer.transaction.Transaction;
import mekanism.port.testframework.mixin.ChunkMapAccess;
import mekanism.port.testframework.mixin.DistanceAccess;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerChunkEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ChunkLevel;
import net.minecraft.server.level.TicketType;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.TicketStorage;

/** В отдельной группе тестов принудительно меняем статус среднего чанка двух нагруженных сетей. */
public final class ChunkNetworkTests implements ModInitializer {
    private static final String ID = "mekanism_gametest:chunk_networks";
    private static final int UNLOADED = ChunkLevel.MAX_LEVEL + 1;
    private static final int END = 47;

    @Override public void onInitialize() {
        ServerLifecycleEvents.SERVER_STARTING.register(server -> DynamicTest.install(server, ID,
                StructureTemplateBuilder.withSize(48, 3, 1)
                        .fill(0, 0, 0, END, 0, 0, MekanismBlocks.BASIC_UNIVERSAL_CABLE.defaultState())
                        .fill(0, 2, 0, END, 2, 0, MekanismBlocks.BASIC_PRESSURIZED_TUBE.defaultState()).build()));
    }

    @GameTest(structure = ID, environment = ID, maxTicks = 400)
    public void middleChunkTransitions(GameTestHelper test) {
        var world = test.getLevel();
        var map = world.getChunkSource().chunkMap;
        var distance = (DistanceAccess) map.getDistanceManager();
        var middle = ChunkPos.containing(test.absolutePos(new BlockPos(24, 0, 0)));
        long key = middle.pack();
        var oxygen = ChemicalResource.of(world.registryAccess().getOrThrow(ChemicalIds.OXYGEN));
        var left = test.getBlockEntity(BlockPos.ZERO, TileEntityUniversalCable.class).getTransmitter();
        var right = test.getBlockEntity(new BlockPos(END, 0, 0), TileEntityUniversalCable.class).getTransmitter();
        var gas = test.getBlockEntity(new BlockPos(0, 2, 0), TileEntityPressurizedTube.class).getTransmitter();
        var farGas = test.getBlockEntity(new BlockPos(END, 2, 0), TileEntityPressurizedTube.class).getTransmitter();
        class Probe {
            int original;
            boolean down, up, unloaded, reloaded;

            void schedule(int next) {
                var old = distance.mekanismtests$getChunk(key);
                var holder = distance.mekanismtests$update(key, next, old, old == null ? UNLOADED : old.getTicketLevel());
                if (next == UNLOADED) ((ChunkMapAccess) map).mekanismtests$processUnloads(() -> true);
                else distance.mekanismtests$pending().add(holder);
            }

            void check(boolean together, int expectedLevel) {
                var holder = distance.mekanismtests$getChunk(key);
                test.assertValueEqual(holder == null ? UNLOADED : holder.getTicketLevel(), expectedLevel, "Уровень среднего чанка");
                var power = left.getTransmitterNetworkNN();
                var pipe = gas.getTransmitterNetworkNN();
                test.assertValueEqual(power == right.getTransmitterNetworkNN(), together, "Связность кабеля");
                test.assertValueEqual(pipe == farGas.getTransmitterNetworkNN(), together, "Связность трубы");
                if (together) {
                    test.assertValueEqual(power.getBuffer(), 48_000L, "Баланс FE после объединения");
                    test.assertValueEqual(pipe.getContainer().amountAsLong(), 24_000L, "Баланс газа после объединения");
                    test.assertValueEqual(pipe.getContainer().resource(), oxygen, "Тип газа");
                }
            }
        }
        var probe = new Probe();
        // У структуры GameTest остаётся FORCED 31. Истечение временного билета чтения
        // пересчитывает уровень по FORCED раньше следующего ручного перехода.
        // Продлеваем только уже выданные UNKNOWN 33 этого чанка до восстановления.
        var tickets = world.getDataStorage().get(TicketStorage.TYPE);
        test.onEachTick(() -> {
            if (!probe.reloaded) {
                for (var ticket : tickets.getTickets(key)) {
                    if (ticket.getType() == TicketType.UNKNOWN && ticket.getTicketLevel() == 33) ticket.resetTicksLeft();
                }
            }
        });
        NeoForge.EVENT_BUS.addListener(ChunkTicketLevelUpdatedEvent.class, event -> {
            if (event.getLevel() == world && event.getChunkPos() == key) {
                if (event.getOldTicketLevel() == 32 && event.getNewTicketLevel() == 33) probe.down = true;
                if (probe.down && event.getOldTicketLevel() == 33 && event.getNewTicketLevel() == 32) probe.up = true;
            }
        });
        ServerChunkEvents.CHUNK_UNLOAD.register((level, chunk) -> {
            if (level == world && chunk.getPos().equals(middle)) probe.unloaded = true;
        });
        ServerChunkEvents.CHUNK_LOAD.register((level, chunk, fresh) -> {
            if (level == world && chunk.getPos().equals(middle) && probe.unloaded) probe.reloaded = true;
        });
        test.startSequence().thenExecuteAfter(6, () -> {
            try (var tx = Transaction.openRoot()) {
                test.assertValueEqual(left.getContainer().insert(48_000, tx, AutomationType.INTERNAL), 48_000, "Загрузка кабеля");
                test.assertValueEqual(gas.getTransmitterNetworkNN().getContainer().insert(oxygen, 24_000, tx, AutomationType.INTERNAL),
                        24_000, "Загрузка трубы");
                tx.commit();
            }
            probe.original = distance.mekanismtests$getChunk(key).getTicketLevel();
            probe.schedule(32);
        }).thenExecuteAfter(5, () -> {
            probe.check(true, 32);
            probe.schedule(33);
        }).thenWaitUntil(() -> test.assertTrue(probe.down, "Нет перехода 32 → 33"))
          .thenExecuteAfter(5, () -> {
              test.assertFalse(probe.unloaded, "Чанк полностью выгружен при уровне 33");
              test.assertFalse(probe.up, "Чанк вернулся к уровню 32 раньше команды");
              probe.check(false, 33);
              probe.schedule(32);
          }).thenWaitUntil(() -> test.assertTrue(probe.up, "Нет перехода 33 → 32"))
          .thenExecuteAfter(5, () -> {
              probe.check(true, 32);
              test.assertFalse(probe.unloaded, "Переход 32 → 33 → 32 вызвал выгрузку");
              probe.schedule(UNLOADED);
          }).thenWaitUntil(() -> test.assertTrue(probe.unloaded, "Нет события выгрузки"))
          .thenExecuteAfter(5, () -> {
              test.assertFalse(probe.reloaded, "Чанк загрузился раньше команды");
              probe.check(false, UNLOADED);
              probe.schedule(probe.original);
          }).thenWaitUntil(() -> test.assertTrue(probe.reloaded, "Нет события загрузки"))
          .thenExecuteAfter(8, () -> {
              probe.check(true, probe.original);
              System.out.println("Mekanism " + middle + " 32 → 33 → 32, unload/load, FE="
                      + left.getTransmitterNetworkNN().getBuffer() + " O2=" + gas.getTransmitterNetworkNN().getContainer().amountAsLong());
          })
          .thenSucceed();
    }
}
