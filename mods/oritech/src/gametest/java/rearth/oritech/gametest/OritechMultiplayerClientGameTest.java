package rearth.oritech.gametest;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestDedicatedServerConnection;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestDedicatedServerContext;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.recipe.v1.sync.ClientRecipeSynchronizedEvent;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import rearth.oritech.block.base.entity.MachineBlockEntity;
import rearth.oritech.block.entity.processing.PulverizerBlockEntity;
import rearth.oritech.client.ui.UpgradableOritechScreen;
import rearth.oritech.init.BlockContent;
import rearth.oritech.init.datamap.DataMapContent;
import rearth.oritech.init.recipes.RecipeContent;
import rearth.oritech.port.neo.client.network.ClientPacketDistributor;
import rearth.oritech.port.neo.registries.datamaps.DataMapSyncPayload;
import rearth.oritech.port.neo.registries.datamaps.DataMapType;
import team.reborn.energy.api.EnergyStorage;

import java.util.concurrent.atomic.AtomicInteger;

/**
 * Клиентский GameTest по сети: выделенный сервер и подключённый клиент. Проверяет то, что в одиночной игре идёт
 * в обход сети: рецепты для JEI, карты данных, меню машины с данными открытия, синхронизацию блок-сущности
 * и serverbound-пакет из GUI.
 * <p>
 * Сервер работает в том же процессе, что и клиент, статические поля у них общие: синхронизацию карт данных
 * проверяем по тому, что клиент заменил карту значений своей копией, декодированной из пакета.
 */
@SuppressWarnings("UnstableApiUsage")
public class OritechMultiplayerClientGameTest implements FabricClientGameTest {
    @Override
    public void runTest(ClientGameTestContext context) {
        var pulverizerRecipes = new AtomicInteger(-1);
        ClientRecipeSynchronizedEvent.EVENT.register((client, recipes) ->
                pulverizerRecipes.set(recipes.getAllOfType(RecipeContent.PULVERIZER.get()).size()));

        try (TestDedicatedServerContext server = context.worldBuilder().createServer()) {
            // карта считается лениво: раскрываем заранее, после этого на входе игрока её меняет только клиент
            Object serverValues = server.computeOnServer(s -> {
                DataMapContent.DESTROYER_CROP_HEIGHT.get(Blocks.SUGAR_CANE);
                return valuesOf(DataMapContent.DESTROYER_CROP_HEIGHT);
            });
            try (TestDedicatedServerConnection connection = server.connect()) {
                connection.waitForChunksRender();
                connection.waitForClientboundPackets();

                check(pulverizerRecipes.get() > 0, "client received pulverizer recipes: " + pulverizerRecipes.get());
                checkDataMapSync(context, server, serverValues);
                checkMachineMenu(context, server, connection);
            }
        }
    }

    private static void checkDataMapSync(ClientGameTestContext context, TestDedicatedServerContext server, Object serverValues) {
        check(server.computeOnServer(s -> ServerPlayNetworking.canSend(player(s), DataMapSyncPayload.TYPE)), "client accepts oritech:data_maps");
        Object clientValues = context.computeOnClient(mc -> valuesOf(DataMapContent.DESTROYER_CROP_HEIGHT));
        check(clientValues != serverValues, "client applied data maps received from the server");
        check(clientValues.equals(serverValues), "synced data maps equal server data maps: " + clientValues + " vs " + serverValues);
    }

    private static void checkMachineMenu(ClientGameTestContext context, TestDedicatedServerContext server, TestDedicatedServerConnection connection) {
        BlockPos pos = server.computeOnServer(s -> {
            var pulverizer = player(s).blockPosition().offset(0, 0, 2);
            player(s).level().setBlockAndUpdate(pulverizer, BlockContent.PULVERIZER.get().defaultBlockState());
            return pulverizer;
        });
        connection.waitForClientboundPackets();

        // правый клик на сервере: меню уходит клиенту с данными открытия (позиция машины)
        server.runOnServer(s -> player(s).level().getBlockState(pos).useWithoutItem(player(s).level(), player(s),
                new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false)));
        context.waitForScreen(UpgradableOritechScreen.class);
        String menuProblem = context.computeOnClient(mc -> {
            var menu = ((UpgradableOritechScreen<?>) mc.gui.screen()).getMenu();
            if (!pos.equals(menu.blockPos)) return "client menu points to " + menu.blockPos;
            return menu.blockEntity instanceof PulverizerBlockEntity be && be.getLevel() == mc.level ? null : "client menu has no pulverizer: " + menu.blockEntity;
        });
        check(menuProblem == null, String.valueOf(menuProblem));

        // энергия, вставленная на сервере, приходит клиенту синхронизацией блок-сущности
        server.runOnServer(s -> {
            var energy = EnergyStorage.SIDED.find(player(s).level(), pos, Direction.NORTH);
            try (var tx = Transaction.openOuter()) {
                energy.insert(1000, tx);
                tx.commit();
            }
        });
        context.waitFor(mc -> mc.level.getBlockEntity(pos) instanceof PulverizerBlockEntity be && be.getEnergyStorage().getAmountAsLong() > 0);
        context.takeScreenshot("oritech-multiplayer-pulverizer");

        // serverbound-пакет из GUI: режим заполнения инвентаря меняется на сервере
        var before = server.computeOnServer(s -> machine(s, pos).getInventoryInputMode());
        check(context.computeOnClient(mc -> ClientPlayNetworking.canSend(MachineBlockEntity.InventoryInputModeSelectorPacket.PACKET_ID)),
                "server accepts oritech:input_mode");
        context.runOnClient(mc -> ClientPacketDistributor.sendToServer(new MachineBlockEntity.InventoryInputModeSelectorPacket(pos)));
        connection.waitForServerboundPackets();
        var after = server.computeOnServer(s -> machine(s, pos).getInventoryInputMode());
        check(after != before, "input mode on server changed: " + before + " -> " + after);

        context.setScreen(() -> null);
        connection.waitForServerboundPackets();
    }

    private static ServerPlayer player(MinecraftServer server) {
        return server.getPlayerList().getPlayers().getFirst();
    }

    private static MachineBlockEntity machine(MinecraftServer server, BlockPos pos) {
        return (MachineBlockEntity) player(server).level().getBlockEntity(pos);
    }

    /** Текущая карта значений: по её смене видно, что клиент применил пакет синхронизации. */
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
