package tlr;

import java.util.UUID;
import mekanism.api.security.SecurityMode;
import mekanism.common.lib.frequency.Frequency.FrequencyIdentity;
import mekanism.common.lib.frequency.FrequencyTypes;
import mekanism.common.network.to_server.PacketPortableTeleporterTeleport;
import mekanism.common.registries.MekanismBlocks;
import mekanism.common.registries.MekanismItems;
import mekanism.common.tile.TileEntityTeleporter;
import mekanism.common.tile.TileEntityTeleporter.TeleporterStatus;
import mekanism.port.neo.network.handling.IPayloadContext;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.fabricmc.fabric.api.transfer.v1.context.ContainerItemContext;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.CommonListenerCookie;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import team.reborn.energy.api.EnergyStorage;

public class TeleportTests {
    private static final boolean RESUME = Boolean.getBoolean("tlr.resume");

    private static ChunkPos load(ServerLevel level, BlockPos pos) {
        var chunk = ChunkPos.containing(pos);
        level.setChunkForced(chunk.x(), chunk.z(), true);
        level.getChunk(pos);
        return chunk;
    }

    private static TileEntityTeleporter gate(ServerLevel level, BlockPos pos, FrequencyIdentity id) {
        var frame = MekanismBlocks.TELEPORTER_FRAME.get().defaultBlockState();
        for (int i = 0; i <= 3; i++) {
            level.setBlockAndUpdate(pos.above(i).east(), frame);
            level.setBlockAndUpdate(pos.above(i).west(), frame);
        }
        level.removeBlock(pos.above(), false);
        level.removeBlock(pos.above(2), false);
        level.setBlockAndUpdate(pos.above(3), frame);
        level.setBlockAndUpdate(pos, MekanismBlocks.TELEPORTER.get().defaultBlockState());
        var tile = (TileEntityTeleporter) level.getBlockEntity(pos);
        tile.applyComponentsFromItemStack(new ItemStack(MekanismBlocks.TELEPORTER));
        tile.getSecurity().setOwnerUUID(id.ownerUUID());
        tile.setFrequency(FrequencyTypes.TELEPORTER, id, id.ownerUUID());
        return tile;
    }

    private static long charge(EnergyStorage power) {
        try (var tx = Transaction.openOuter()) {
            long accepted = power.insert(20_000, tx);
            tx.commit();
            return accepted;
        }
    }

    private static ItemEntity cargo(ServerLevel level, BlockPos pos) {
        var item = new ItemEntity(level, pos.getX() + 0.5, pos.getY() + 1, pos.getZ() + 0.5, new ItemStack(Items.QUARTZ, 9));
        item.setDeltaMovement(Vec3.ZERO);
        return item;
    }

    @GameTest(maxTicks = 3000)
    public void stationary(GameTestHelper test) {
        var world = test.getLevel();
        var nether = world.getServer().getLevel(Level.NETHER);
        // Вне очищаемой области GameTest, чтобы во второй JVM проверить тот же блок.
        var from = new BlockPos(488, 80, 488);
        var to = new BlockPos(61, 80, 61);
        var local = from.east(4);
        var a = load(world, from);
        var b = load(nether, to);
        var saved = (TileEntityTeleporter) world.getBlockEntity(from);
        test.assertTrue((saved != null) == RESUME, "Станция из сохранения");
        var id = new FrequencyIdentity("station", SecurityMode.PRIVATE, RESUME ? saved.getOwnerUUID() : UUID.randomUUID());
        var source = RESUME ? saved : gate(world, from, id);
        var power = EnergyStorage.SIDED.find(world, from, Direction.UP);
        var item = cargo(world, from);
        var localItem = cargo(world, from);
        test.assertValueEqual(power.getAmount(), RESUME ? 8_791L : 0L, "Начальный заряд станции");
        test.startSequence().thenWaitUntil(() -> {
            test.assertTrue(world.areEntitiesActuallyLoadedAndTicking(a), "Загрузка чанка станции");
            test.assertTrue(nether.areEntitiesActuallyLoadedAndTicking(b), "Загрузка чанка Незера");
        }).thenExecute(() -> world.addFreshEntity(item)).thenIdle(4).thenExecute(() -> {
            test.assertValueEqual(source.status, TeleporterStatus.NO_DESTINATION, "Без приёмника");
            test.assertValueEqual(power.getAmount(), RESUME ? 8_791L : 0L, "Списание без приёмника");
            test.assertValueEqual(item.blockPosition(), from.above(), "Груз без приёмника");
            if (RESUME) test.assertValueEqual(charge(power), 1_209L, "Подзарядка после перезапуска");
            gate(nether, to, id);
        }).thenIdle(4).thenExecute(() -> {
            if (!RESUME) {
                test.assertValueEqual(source.status, TeleporterStatus.NOT_ENOUGH_ENERGY, "Пустая станция");
                test.assertTrue(world.getEntity(item.getUUID()) == item, "Доставка без энергии");
                test.assertValueEqual(charge(power), power.getCapacity(), "Полный заряд станции");
            }
        }).thenIdle(6).thenExecute(() -> {
            // После масштабирования X и Z в 1:8 расстояние чуть больше блока. Цена 100 + 1000 + 2.
            System.out.printf("TLR station resume=%s capacity=%d balance=%d status=%s origin=%s nether=%s%n",
                    RESUME, power.getCapacity(), power.getAmount(), source.status,
                    world.getEntity(item.getUUID()) != null, nether.getEntity(item.getUUID()) != null);
            test.assertTrue(world.getEntity(item.getUUID()) == null, "Груз остался в обычном мире: " + source.status);
            var delivered = (ItemEntity) nether.getEntity(item.getUUID());
            test.assertValueEqual(delivered.blockPosition(), to.above(), "Адрес в Незере");
            test.assertTrue(ItemStack.matches(new ItemStack(Items.QUARTZ, 9), delivered.getItem()), "Груз в Незере");
            test.assertValueEqual(power.getCapacity(), 10_000L, "Ёмкость стационарного");
            test.assertValueEqual(power.getAmount(), 10_000L - 1_102, "Цена перехода в Незер");
            delivered.discard();
            nether.removeBlock(to, false);
            gate(world, local, id);
            world.addFreshEntity(localItem);
        }).thenIdle(6).thenExecute(() -> {
            test.assertValueEqual(localItem.blockPosition(), local.above(), "Местная доставка");
            test.assertValueEqual(power.getAmount(), 10_000L - 1_102 - 107, "Местная цена станции");
            localItem.discard();
            world.removeBlock(local, false);
            world.getServer().saveEverything(true, true, true);
            System.out.println("TLR local station cost=107 balance=" + power.getAmount());
        }).thenSucceed();
    }

    @GameTest(maxTicks = 400)
    public void portable(GameTestHelper test) {
        var world = test.getLevel();
        var nether = world.getServer().getLevel(Level.NETHER);
        var start = new BlockPos(808, 80, 808);
        var to = new BlockPos(101, 80, 101);
        var local = start.east(4);
        load(world, start);
        load(nether, to);
        var player = (ServerPlayer) test.makeMockServerPlayer(GameType.SURVIVAL);
        new ServerGamePacketListenerImpl(world.getServer(), new Connection(PacketFlow.SERVERBOUND), player,
                CommonListenerCookie.createInitial(player.getGameProfile(), false));
        test.assertValueEqual(player.gameMode(), GameType.SURVIVAL, "Режим игрока");
        player.setPos(start.getX(), start.getY(), start.getZ());
        var hand = InteractionHand.MAIN_HAND;
        player.setItemInHand(hand, MekanismItems.PORTABLE_TELEPORTER.asStack());
        var power = EnergyStorage.ITEM.find(player.getMainHandItem(), ContainerItemContext.forPlayerInteraction(player, hand));
        var id = new FrequencyIdentity("hand", SecurityMode.PRIVATE, player.getUUID());
        var packet = new PacketPortableTeleporterTeleport(hand, id);
        var context = IPayloadContext.of(player, null);
        gate(world, local, id);
        packet.handle(context);
        test.assertValueEqual(player.blockPosition(), start, "Местный переход без энергии");
        world.removeBlock(local, false);
        var dest = gate(nether, to, id);
        var freq = dest.getFrequency(FrequencyTypes.TELEPORTER);
        test.assertValueEqual(power.getCapacity(), 1_000L, "Ёмкость переносного");
        test.assertValueEqual(TileEntityTeleporter.calculateEnergyCost(player, dest.getTileGlobalPos(), true), 1_100,
                "Минимальная межмировая цена переносного");
        var sequence = test.startSequence();
        // Внешнее питание до предела, затем ещё три попытки подпитки и перехода в тот же тик.
        for (int i = 0; i < 103; i++) {
            long expected = Math.min(1_000, (i + 1) * 10);
            sequence.thenIdle(1).thenExecute(() -> {
                charge(power);
                test.assertValueEqual(power.getAmount(), expected, "Подпитка предмета");
                test.assertValueEqual(freq.getClosestCoords(world.dimension(), start), dest.getTileGlobalPos(), "Цель в Незере");
                packet.handle(context);
                test.assertTrue(player.level() == world && player.blockPosition().equals(start), "Межмировой переход предметом");
                test.assertValueEqual(power.getAmount(), expected, "Списание при отказе");
            });
        }
        sequence.thenExecute(() -> {
            nether.removeBlock(to, false);
            test.assertTrue(freq.getActiveCoords().isEmpty(), "Нет приёмника");
            packet.handle(context);
            test.assertValueEqual(player.blockPosition(), start, "Перенос без приёмника");
            test.assertValueEqual(power.getAmount(), 1_000L, "Списание без приёмника");
            gate(world, local, id);
            packet.handle(context);
            test.assertValueEqual(player.blockPosition(), local.above(), "Переход в своём мире");
            test.assertValueEqual(power.getAmount(), 896L, "Цена переносного в своём мире");
            System.out.printf("TLR portable resume=%s capacity=1000 nether=blocked local=104 balance=%d%n", RESUME, power.getAmount());
            world.removeBlock(local, false);
        }).thenSucceed();
    }
}
