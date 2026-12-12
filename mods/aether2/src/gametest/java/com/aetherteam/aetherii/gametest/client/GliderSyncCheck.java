package com.aetherteam.aetherii.gametest.client;

import com.aetherteam.aetherii.attachment.AetherIIDataAttachments;
import com.aetherteam.aetherii.item.AetherIIItems;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestDedicatedServerConnection;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestDedicatedServerContext;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;

import java.util.List;
import java.util.Set;

@SuppressWarnings("UnstableApiUsage")
final class GliderSyncCheck {
    private GliderSyncCheck() {}

    static void run(ClientGameTestContext context, TestDedicatedServerContext server,
                    TestDedicatedServerConnection connection, List<String> failures) {
        var glider = AetherIIItems.BLUE_AERCLOUD_GLIDER;
        var reserve = BuiltInRegistries.ITEM.wrapAsHolder(AetherIIItems.PURPLE_AERCLOUD_GLIDER);
        var playerType = AetherIIDataAttachments.PLAYER;
        var abilityType = AetherIIDataAttachments.ABILITY_BEHAVIOR;
        context.waitFor(mc -> mc.player.onGround(), 200);
        server.runOnServer(s -> {
            var player = s.getPlayerList().getPlayers().getFirst();
            player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(glider));
            player.inventoryMenu.broadcastChanges();
            player.teleportTo(player.level(), player.getX(), player.getY() + 24, player.getZ(), Set.of(), 0, 0, true);
        });
        context.waitFor(mc -> !mc.player.onGround() && mc.player.getMainHandItem().is(glider), 200);
        context.runOnClient(mc -> {
            var player = mc.player;
            var local = player.getAttachedOrThrow(playerType);
            local.mouseInput(player, true, 1);
            mc.gameMode.useItem(player, InteractionHand.MAIN_HAND);
            if (!local.isUseToggled() || !player.isUsingItem()) throw new AssertionError("Не удалось открыть глайдер");
            // Вне рамки интенсивность убывает на 0,05 за тик. Отправка движения не должна обнулять переход.
            local.portalIntensity = 1.0F;
            local.oPortalIntensity = 1.0F;
            if (!Boolean.TRUE.equals(player.getAttachedOrThrow(abilityType).getCanRefuelAbilities().get(reserve)))
                throw new AssertionError("Перед полётом не зарядилась запасная способность");
        });

        context.getInput().holdKey(options -> options.keyUp);
        try {
            server.waitFor(s -> s.getPlayerList().getPlayers().getFirst().getAttachedOrThrow(playerType).isMovingHorizontally(), 100);
            // Дождаться публикации вложений в конце серверного тика и применения пакетов на клиенте.
            context.waitTicks(2);
            connection.waitForClientboundPackets();
            context.runOnClient(mc -> {
                var player = mc.player;
                var local = player.getAttachedOrThrow(playerType);
                var abilities = player.getAttachedOrThrow(abilityType);
                if (!local.isUseToggled() || !player.isUsingItem())
                    failures.add("движение закрыло глайдер или сбросило режим переключения");
                if (local.getPortalIntensity() <= 0 || local.getOldPortalIntensity() <= 0)
                    failures.add("синхронизация движения сбросила анимацию портала");
                if (!Boolean.TRUE.equals(abilities.getCanRefuelAbilities().get(reserve)))
                    failures.add("при синхронизации таймера сгорел заряд второго глайдера");
            });
        } finally {
            context.getInput().releaseKey(options -> options.keyUp);
        }
    }
}
