package mekanism.port.machinery;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicBoolean;
import mekanism.api.security.SecurityMode;
import mekanism.api.text.EnumColor;
import mekanism.common.entity.EntityRobit;
import mekanism.common.lib.frequency.Frequency.FrequencyIdentity;
import mekanism.common.lib.frequency.FrequencyTypes;
import mekanism.common.registries.MekanismBlocks;
import mekanism.common.registries.MekanismItems;
import mekanism.common.tile.TileEntityBoundingBlock;
import mekanism.common.tile.TileEntityTeleporter;
import mekanism.common.tile.machine.TileEntityDigitalMiner;
import mekanism.port.neo.transfer.item.ItemResource;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerChunkEvents;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;

import static mekanism.port.machinery.MachineryRig.*;

/** Две отдельные JVM. За пределами мира остаются только ревизия, координаты и UUID для сверки. */
public class MachineryWorld {
    private static final Path MARKER = Path.of("machinery-position.txt");

    @GameTest(structure = ROOM, maxTicks = 800)
    public void persistentMachines(GameTestHelper test) throws IOException {
        test.assertTrue(Path.of("").toAbsolutePath().normalize().endsWith(Path.of("build", "gametest", "machinery-world")),
              "Требуется отдельный мир для проверки сохранения");
        String head = System.getProperty("mekanism.test.head");
        if ("save".equals(System.getProperty("mekanism.test.machinery"))) {
            Files.deleteIfExists(MARKER);
            save(test, head);
        } else {
            var lines = Files.readAllLines(MARKER);
            test.assertValueEqual(lines.getFirst(), head, "Ревизия при сохранении мира");
            resume(test, BlockPos.of(Long.parseLong(lines.get(1))), UUID.fromString(lines.get(2)), UUID.fromString(lines.get(3)));
        }
    }

    private static void save(GameTestHelper test, String head) {
        var world = test.getLevel();
        var room = ChunkPos.containing(test.absolutePos(A));
        var chunk = new ChunkPos(room.x() + 24, room.z());
        var pos = new BlockPos((chunk.x() << 4) + 5, 64, (chunk.z() << 4) + 5);
        var pad = pos.south(6);
        var target = pos.east(6);
        var unloaded = new AtomicBoolean();
        ServerChunkEvents.CHUNK_UNLOAD.register((level, lost) -> {
            if (level == world && lost.getPos().equals(chunk)) unloaded.set(true);
        });
        world.setChunkForced(chunk.x(), chunk.z(), true);
        world.getChunk(pos);
        test.assertTrue(world.isEmptyBlock(pos), "Стенд сохранения уже занят");
        var user = player(test, pad.south(2));
        var owner = user.getUUID();
        var miner = miner(test, pos, owner);
        world.setBlockAndUpdate(pos.east(2).below(), Blocks.GOLD_BLOCK.defaultBlockState());
        miner.getInventorySlots().getFirst().setContents(ItemResource.of(Items.DIRT), 2, null);
        miner.start();
        world.setBlockAndUpdate(pad, MekanismBlocks.CHARGEPAD.get().defaultBlockState());
        var robotId = new java.util.concurrent.atomic.AtomicReference<UUID>();
        var id = new FrequencyIdentity("save", SecurityMode.PRIVATE, owner);
        var gate = gate(test, target, id);
        gate.getEnergyContainer().setEnergy(721, null);
        var freq = gate.getFrequency(FrequencyTypes.TELEPORTER);
        freq.setColor(EnumColor.RED);
        var source = gate(test, test.absolutePos(A), id);
        test.startSequence().thenWaitUntil(() -> {
            test.assertValueEqual(miner.getToMine(), 1, "Поиск перед выгрузкой");
            test.assertTrue(source.status.isReady(), "Связь перед выгрузкой");
            test.assertTrue(world.areEntitiesActuallyLoadedAndTicking(chunk), "Чанк ещё не обрабатывает сущности");
        }).thenExecute(() -> {
            var robot = deploy(test, user, pad, MekanismItems.ROBIT.asStack());
            robotId.set(robot.getUUID());
            robot.getEnergyContainer().setEnergy(731, null);
            robot.getInventorySlots().getFirst().setContents(ItemResource.of(Items.DIAMOND), 11, null);
            robot.setSecurityMode(SecurityMode.PRIVATE, null);
            robot.setDropPickup(true);
        }).thenIdle(5).thenExecute(() -> {
            miner.stop();
            miner.getEnergyContainer().setEnergy(2_400, null);
            test.assertFalse(miner.isRunning(), "Остановка до сохранения");
            world.getServer().saveEverything(true, true, true);
            world.setChunkForced(chunk.x(), chunk.z(), false);
        }).thenWaitUntil(() -> test.assertTrue(unloaded.get(), "Выгрузка дальнего чанка"))
              .thenIdle(5).thenExecute(() -> {
                  test.assertFalse(source.status.isReady(), "Осталась связь с выгруженным пунктом");
                  test.assertValueEqual(freq.getActiveCoords().size(), 1, "Адрес выгруженного пункта");
                  test.assertTrue(world.getChunkSource().getChunkNow(chunk.x(), chunk.z()) == null, "Чанк загружен повторно");
                  test.assertTrue(world.getEntity(robotId.get()) == null, "Robit не выгружен");
                  world.removeBlock(source.getBlockPos(), false);
                  world.getServer().saveEverything(true, true, true);
                  try {
                      Files.write(MARKER, List.of(head, Long.toString(pos.asLong()), owner.toString(), robotId.get().toString()));
                  } catch (IOException e) {
                      throw test.assertionException(e.toString());
                  }
                  System.out.println("Mekanism machinery save " + chunk + " unload=true, Robit=" + robotId.get());
              }).thenSucceed();
    }

    private static void resume(GameTestHelper test, BlockPos pos, UUID owner, UUID robotId) {
        var world = test.getLevel();
        var chunk = ChunkPos.containing(pos);
        var pad = pos.south(6);
        var target = pos.east(6);
        var id = new FrequencyIdentity("save", SecurityMode.PRIVATE, owner);
        var freq = FrequencyTypes.TELEPORTER.getFrequency(id, owner);
        test.assertTrue(freq != null && freq.getActiveCoords().isEmpty(), "Частота до загрузки чанка");
        test.assertValueEqual(freq.getColor(), EnumColor.RED, "Цвет частоты с диска");
        world.setChunkForced(chunk.x(), chunk.z(), true);
        var miner = (TileEntityDigitalMiner) world.getBlockEntity(pos);
        var gate = (TileEntityTeleporter) world.getBlockEntity(target);
        test.assertTrue(miner != null && gate != null, "Обе машины из сохранённого чанка");
        test.assertTrue(world.getBlockEntity(pos.above()) instanceof TileEntityBoundingBlock top && top.getMainTile() == miner,
              "Привязка верхнего порта после восстановления");
        test.assertValueEqual(miner.getRadius(), 3, "Радиус");
        test.assertValueEqual(miner.getMinY(), pos.getY() - 1, "Минимум Y");
        test.assertValueEqual(miner.getMaxY(), pos.getY() - 1, "Максимум Y");
        test.assertValueEqual(miner.getFilterManager().count(), 1, "Фильтр после загрузки");
        test.assertValueEqual(miner.getOwnerUUID(), owner, "Владелец Digital Miner");
        test.assertValueEqual(miner.getSecurity().getMode(), SecurityMode.PRIVATE, "Защита Digital Miner");
        var source = gate(test, test.absolutePos(A), id);
        test.startSequence().thenWaitUntil(() -> {
            test.assertTrue(world.getEntity(robotId) instanceof EntityRobit, "Robit не восстановлен");
            test.assertValueEqual(miner.getToMine(), 1, "Повторный поиск");
            test.assertTrue(source.status.isReady(), "Повторная связь");
        }).thenExecute(() -> {
            var robot = (EntityRobit) world.getEntity(robotId);
            test.assertValueEqual(robot.getHome(), GlobalPos.of(world.dimension(), pad), "Площадка Robit");
            test.assertValueEqual(robot.getOwnerUUID(), owner, "Владелец Robit");
            test.assertValueEqual(robot.getSecurityMode(), SecurityMode.PRIVATE, "Защита Robit");
            test.assertTrue(robot.getDropPickup(), "Сброшен подбор");
            test.assertValueEqual(robot.getEnergyContainer().getAmountAsLong(), 731L, "Заряд Robit");
            test.assertValueEqual(count(robot.getInventorySlots(), Items.DIAMOND), 11L, "Груз Robit");
            test.assertValueEqual(world.getEntitiesOfClass(EntityRobit.class, new AABB(pad).inflate(5)).size(), 1, "Дубль Robit");
            test.assertTrue(gate.getFrequency(FrequencyTypes.TELEPORTER) == freq, "Привязка телепорта к частоте");
            test.assertValueEqual(freq.getActiveCoords().size(), 2, "Оба адреса");
            test.assertValueEqual(freq.getClosestCoords(source.getTileGlobalPos()), gate.getTileGlobalPos(), "Адрес приёмника");
            test.assertValueEqual(gate.getEnergyContainer().getAmountAsLong(), 721L, "Заряд телепорта");
            test.assertFalse(miner.isRunning(), "Самопроизвольный пуск");
            test.assertValueEqual(miner.getEnergyContainer().getAmountAsLong(), 2_400L, "Энергия остановленного механизма");
            test.assertValueEqual(count(miner.getInventorySlots(), Items.DIRT), 2L, "Запас замены");
            miner.start();
        }).thenWaitUntil(() -> test.assertTrue(world.getBlockState(pos.east(2).below()).is(Blocks.DIRT), "Добыча после запуска"))
              .thenIdle(10).thenExecute(() -> {
                  test.assertValueEqual(count(miner.getInventorySlots(), Items.DIRT), 1L, "Расход запаса");
                  test.assertValueEqual(count(miner.getInventorySlots(), Items.GOLD_BLOCK), 1L, "Золото после восстановления");
                  test.assertValueEqual(miner.getEnergyContainer().getAmountAsLong(), 2_400L - miner.energyContainer().getEnergyPerTick(), "Оплата одного тика");
                  test.assertTrue(world.getEntitiesOfClass(ItemEntity.class, new AABB(pos).inflate(8)).isEmpty(), "Лишний дроп");
                  world.setChunkForced(chunk.x(), chunk.z(), false);
                  System.out.println("Mekanism machinery resume " + chunk + " gold=1, diamonds=11, Robit=" + robotId);
              }).thenSucceed();
    }
}
