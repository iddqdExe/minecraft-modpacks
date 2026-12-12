package owmii.powah.gametest;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestDedicatedServerConnection;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestDedicatedServerContext;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import owmii.powah.api.MagmatorFuelValue;
import owmii.powah.api.PowahAPI;
import owmii.powah.block.Blcks;
import owmii.powah.block.Tier;
import owmii.powah.block.furnator.FurnatorBlockEntity;
import owmii.powah.client.screen.container.FurnatorScreen;
import owmii.powah.inventory.FurnatorMenu;
import owmii.powah.lib.datamap.DataMapSyncPayload;
import owmii.powah.lib.datamap.DataMapType;
import owmii.powah.lib.logistics.Redstone;
import owmii.powah.network.Network;
import owmii.powah.network.packet.NextRedstoneModePacket;

/**
 * Клиентский GameTest по сети: выделенный сервер и подключённый к нему клиент. Проверяет то, что в одиночной
 * игре идёт в обход сети: синхронизацию data maps, открытие меню машины с данными открытия и serverbound-пакет.
 * <p>
 * Сервер здесь работает в том же процессе, что и клиент, и статические поля у них общие. Поэтому синхронизацию
 * data maps проверяем так: клиент должен заменить карту значений своей копией, декодированной из пакета.
 */
@SuppressWarnings("UnstableApiUsage")
public class PowahMultiplayerClientGameTest implements FabricClientGameTest {
    @Override
    public void runTest(ClientGameTestContext context) {
        try (TestDedicatedServerContext server = context.worldBuilder().createServer()) {
            // Теги раскрываем заранее: после этого на входе игрока карту значений меняет только клиент.
            Object serverValues = server.computeOnServer(s -> {
                MagmatorFuelValue.DATA_MAP_TYPE.asMap();
                return valuesOf(MagmatorFuelValue.DATA_MAP_TYPE);
            });
            try (TestDedicatedServerConnection connection = server.connect()) {
                connection.waitForChunksRender();
                connection.waitForClientboundPackets();
                checkDataMapSync(context, server, serverValues);
                checkMenuAndServerboundPacket(context, server, connection);
            }
        }
    }

    private static void checkDataMapSync(ClientGameTestContext context, TestDedicatedServerContext server, Object serverValues) {
        boolean clientListens = server.computeOnServer(s -> ServerPlayNetworking.canSend(player(s), DataMapSyncPayload.TYPE));
        check(clientListens, "client accepts powah:data_maps");

        Object clientValues = context.computeOnClient(mc -> valuesOf(MagmatorFuelValue.DATA_MAP_TYPE));
        check(clientValues != serverValues, "client applied data maps received from the server");
        check(clientValues.equals(serverValues), "synced data maps equal server data maps: " + clientValues + " vs " + serverValues);
        int lava = context.computeOnClient(mc -> PowahAPI.getMagmaticFluidEnergyProduced(Fluids.LAVA));
        check(lava == 10000, "magmator fuel for lava on client: " + lava);
    }

    private static void checkMenuAndServerboundPacket(ClientGameTestContext context, TestDedicatedServerContext server,
            TestDedicatedServerConnection connection) {
        BlockPos pos = server.computeOnServer(s -> {
            ServerPlayer player = player(s);
            BlockPos furnator = player.blockPosition().offset(0, 0, 2);
            player.level().setBlockAndUpdate(furnator, Blcks.FURNATOR.get(Tier.BASIC).defaultBlockState());
            return furnator;
        });
        connection.waitForClientboundPackets();

        // Правый клик по машине на сервере: меню уходит клиенту с BlockPos в данных открытия.
        server.runOnServer(s -> {
            ServerPlayer player = player(s);
            player.level().getBlockState(pos).useWithoutItem(player.level(), player,
                    new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false));
        });
        context.waitForScreen(FurnatorScreen.class);
        int serverMenuId = server.computeOnServer(s -> player(s).containerMenu instanceof FurnatorMenu menu ? menu.containerId : -1);
        String menuProblem = context.computeOnClient(mc -> {
            FurnatorMenu menu = ((FurnatorScreen) mc.gui.screen()).getMenu();
            if (!(menu.blockEntity instanceof FurnatorBlockEntity be)) {
                return "client menu has no furnator block entity: " + menu.blockEntity;
            }
            if (!be.getBlockPos().equals(pos) || be.getLevel() != mc.level) {
                return "client menu points to " + be.getBlockPos() + " in " + be.getLevel();
            }
            return menu.containerId == serverMenuId ? null : "menu ids differ: client " + menu.containerId + ", server " + serverMenuId;
        });
        check(menuProblem == null, String.valueOf(menuProblem));
        context.takeScreenshot("powah-multiplayer-furnator");

        // Serverbound-пакет из GUI: режим редстоуна меняется на сервере и возвращается клиенту синхронизацией.
        Redstone before = server.computeOnServer(s -> furnator(s, pos).getRedstoneMode());
        check(context.computeOnClient(mc -> ClientPlayNetworking.canSend(NextRedstoneModePacket.TYPE)),
                "server accepts powah:next_redstone_mode");
        context.runOnClient(mc -> Network.toServer(new NextRedstoneModePacket(pos)));
        connection.waitForServerboundPackets();
        Redstone after = server.computeOnServer(s -> furnator(s, pos).getRedstoneMode());
        check(after == before.next(), "redstone mode on server: " + before + " -> " + after);
        context.waitFor(mc -> mc.level.getBlockEntity(pos) instanceof FurnatorBlockEntity be && be.getRedstoneMode() == after);

        context.setScreen(() -> null);
        connection.waitForServerboundPackets();
    }

    private static ServerPlayer player(MinecraftServer server) {
        return server.getPlayerList().getPlayers().getFirst();
    }

    private static FurnatorBlockEntity furnator(MinecraftServer server, BlockPos pos) {
        return (FurnatorBlockEntity) player(server).level().getBlockEntity(pos);
    }

    /** Текущая карта значений data map: по её смене видно, что клиент применил пакет синхронизации. */
    private static Object valuesOf(DataMapType<?, ?> type) {
        try {
            var field = DataMapType.class.getDeclaredField("values");
            field.setAccessible(true);
            return field.get(type);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("DataMapType.values is not readable", e);
        }
    }

    private static void check(boolean condition, String message) {
        if (!condition) {
            throw new AssertionError(message);
        }
    }
}
