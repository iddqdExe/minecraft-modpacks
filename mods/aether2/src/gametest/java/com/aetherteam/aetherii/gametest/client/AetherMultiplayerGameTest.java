package com.aetherteam.aetherii.gametest.client;

import com.aetherteam.aetherii.attachment.AetherIIDataAttachments;
import com.aetherteam.aetherii.block.AetherIIBlocks;
import com.aetherteam.aetherii.entity.AetherIIEntityTypes;
import com.aetherteam.aetherii.entity.passive.Moa;
import com.aetherteam.aetherii.client.gui.screen.guidebook.GuidebookEquipmentScreen;
import com.aetherteam.aetherii.inventory.menu.GuidebookEquipmentMenu;
import com.aetherteam.aetherii.item.AetherIIItems;
import com.aetherteam.aetherii.network.packet.clientbound.ClientGrabItemPacket;
import com.aetherteam.aetherii.network.packet.clientbound.DataMapSyncPacket;
import com.aetherteam.aetherii.network.packet.serverbound.OpenGuidebookPacket;
import fuzs.forgeconfigapiport.fabric.impl.handler.ServerLifecycleHandler;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestDedicatedServerConnection;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestDedicatedServerContext;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;

import static com.aetherteam.aetherii.data.resources.registries.AetherIIDataMaps.AMBER_HOURGLASS_FUELS;

@SuppressWarnings("UnstableApiUsage")
public class AetherMultiplayerGameTest implements FabricClientGameTest {
    @Override
    public void runTest(ClientGameTestContext context) {
        try (TestDedicatedServerContext server = context.worldBuilder().createServer()) {
            var failures = new ArrayList<String>();
            CompanionFixture companion = null;
            AerbunnyMountCheck mounted = null;
            for (int visit = 1; visit <= 2; visit++) {
                // В ClientGameTest клиент и выделенный сервер делят один ConfigTracker.
                // DISCONNECT выгружает SERVER-конфиги обоих. Перед повторным входом
                // восстанавливаем их из файлов сервера для настоящего sync_config.
                if (visit > 1) server.runOnServer(ServerLifecycleHandler::onServerStarting);
                // Процесс общий. Сохраняем карту до JOIN, чтобы обнаружить отсутствие декодирования на клиенте.
                var before = server.computeOnServer(s -> AMBER_HOURGLASS_FUELS.directValues());
                try (TestDedicatedServerConnection connection = server.connect()) {
                    connection.waitForChunksRender();
                    connection.waitForClientboundPackets();
                    server.runOnServer(s -> {
                        check(ServerPlayNetworking.canSend(player(s), DataMapSyncPacket.TYPE), "Клиент не принимает sync_data_maps");
                        check(ServerPlayNetworking.canSend(player(s), ClientGrabItemPacket.TYPE), "Клиент не принимает grab_from_inventory");
                    });
                    context.runOnClient(mc -> {
                        // Наблюдатель получает запас сил Моа, но не серверный таймер восстановления.
                        var remoteMoa = new Moa(AetherIIEntityTypes.MOA, mc.level);
                        remoteMoa.setRemainingStamina(1);
                        remoteMoa.setStaminaHealCooldown(0);
                        remoteMoa.tick();
                        check(remoteMoa.getRemainingStamina() == 1, "Наблюдатель самовольно восстановил выносливость Моа");
                        var after = AMBER_HOURGLASS_FUELS.directValues();
                        check(before != after && before.equals(after), "Клиент не получил копию карты топлива");
                        var amber = BuiltInRegistries.ITEM.getResourceKey(AetherIIItems.GOLDEN_AMBER).orElseThrow();
                        var fuel = AMBER_HOURGLASS_FUELS.get(amber);
                        check(fuel != null && fuel.powerTime() == 400, "Неверное время работы золотого янтаря");
                        check(fuel != before.get(amber), "Значение топлива осталось серверным объектом");
                        var block = BuiltInRegistries.ITEM.getResourceKey(AetherIIBlocks.GOLDEN_AMBER_BLOCK.asItem()).orElseThrow();
                        var blockFuel = AMBER_HOURGLASS_FUELS.get(block);
                        check(blockFuel != null && blockFuel.powerTime() == 4000, "Неверное время работы блока янтаря");
                    });
                    if (visit == 2) {
                        var returning = companion;
                        server.runOnServer(s -> {
                            check(returning.storedBy(player(s)), "При повторном входе в колокольчике нет прежнего спутника");
                            check(s.overworld().getEntity(returning.id()) == null, "Дубликат спутника при повторном входе");
                        });
                        context.waitFor(mc -> returning.storedBy(mc.player), 200);
                        mounted.verify(context, server, "после повторного входа", failures);
                    }
                    if (visit == 1) {
                        GliderSyncCheck.run(context, server, connection, failures);
                        checkRespawn(context, server, connection);
                    }
                    checkGuidebook(context, server, connection, visit);
                    if (visit == 1) {
                        var active = server.computeOnServer(s -> CompanionFixture.spawn(player(s), player(s).blockPosition().south(2)));
                        context.waitFor(mc -> active.activeFor(mc.player), 200);
                        companion = active;
                        mounted = AerbunnyMountCheck.mount(context, server, connection, failures);
                    }
                }
                server.waitFor(s -> s.getPlayerList().getPlayers().isEmpty());
                var id = companion.id();
                server.runOnServer(s -> check(s.overworld().getEntity(id) == null, "После выхода владельца спутник остался в мире"));
            }
            check(failures.isEmpty(), String.join(" | ", failures));
        }
    }

    private static void checkRespawn(ClientGameTestContext context, TestDedicatedServerContext server,
                                     TestDedicatedServerConnection connection) {
        var type = AetherIIDataAttachments.GUIDEBOOK_DISCOVERY;
        int entries = server.computeOnServer(s -> player(s).getAttachedOrThrow(type).getBestiaryEntries().size());
        check(entries > 0, "Сервер не заполнил бестиарий до смерти");
        server.runOnServer(s -> player(s).kill(player(s).level()));
        context.waitFor(mc -> mc.player != null && mc.player.isDeadOrDying(), 200);
        context.runOnClient(mc -> mc.player.respawn());
        connection.waitForServerboundPackets();
        server.waitFor(s -> player(s).isAlive());
        context.waitFor(mc -> mc.player != null && mc.player.isAlive()
                && mc.player.hasAttached(type) && mc.player.getAttachedOrThrow(type).getBestiaryEntries().size() == entries, 200);
        connection.waitForClientboundPackets();
    }

    private static void checkGuidebook(ClientGameTestContext context, TestDedicatedServerContext server,
                                       TestDedicatedServerConnection connection, int visit) {
        // При повторном входе меняем количество, чтобы прежнее состояние экрана не дало ложный успех.
        int count = 2 + visit;
        server.runOnServer(s -> {
            ServerPlayer player = player(s);
            check(player.containerMenu == player.inventoryMenu, "При входе уже открыто меню");
            // В выживании источник предмета — серверный курсор, в творческом режиме — пакет от клиента.
            if (!player.isCreative()) {
                player.containerMenu.setCarried(new ItemStack(AetherIIItems.GOLDEN_AMBER, count));
            }
        });
        context.runOnClient(mc -> {
            check(ClientPlayNetworking.canSend(OpenGuidebookPacket.TYPE), "Сервер не принимает open_guidebook");
            ClientPlayNetworking.send(new OpenGuidebookPacket(new ItemStack(AetherIIItems.GOLDEN_AMBER, count)));
        });
        connection.waitForServerboundPackets();
        var menu = server.computeOnServer(s -> {
            if (!(player(s).containerMenu instanceof GuidebookEquipmentMenu opened)) {
                throw new AssertionError("Сервер не обработал запрос на открытие путеводителя");
            }
            check(carriesAmber(opened.getCarried(), count), "Сервер потерял предмет при открытии путеводителя");
            return opened;
        });
        context.waitForScreen(GuidebookEquipmentScreen.class);
        connection.waitForClientboundPackets();
        context.runOnClient(mc -> {
            var client = ((GuidebookEquipmentScreen) mc.gui.screen()).getMenu();
            check(client == mc.player.containerMenu && client != menu, "Экран не привязан к клиентскому меню");
            check(client.containerId == menu.containerId, "У клиента и сервера разные ID меню");
            check(carriesAmber(client.getCarried(), count), "Клиент не получил янтарь на курсоре");
        });
        context.takeScreenshot("aether-guidebook-" + visit);
        context.runOnClient(mc -> mc.player.closeContainer());
        connection.waitForServerboundPackets();
        server.waitFor(s -> player(s).containerMenu == player(s).inventoryMenu);
    }

    private static boolean carriesAmber(ItemStack stack, int count) {
        return stack.is(AetherIIItems.GOLDEN_AMBER) && stack.getCount() == count;
    }

    private static ServerPlayer player(MinecraftServer server) {
        return server.getPlayerList().getPlayers().getFirst();
    }

    private static void check(boolean result, String message) {
        if (!result) throw new AssertionError(message);
    }
}
