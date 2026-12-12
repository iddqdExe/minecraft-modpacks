package com.aetherteam.aetherii.gametest.client;

import com.aetherteam.aetherii.attachment.AetherIIDataAttachments;
import com.aetherteam.aetherii.entity.AetherIIEntityTypes;
import com.aetherteam.aetherii.entity.passive.Aerbunny;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestDedicatedServerConnection;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestDedicatedServerContext;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.EntityHitResult;

import java.util.List;
import java.util.UUID;

@SuppressWarnings("UnstableApiUsage")
record AerbunnyMountCheck(UUID id) {
    static AerbunnyMountCheck mount(ClientGameTestContext context, TestDedicatedServerContext server,
                                     TestDedicatedServerConnection connection, List<String> failures) {
        // Второй аэркролик, без колокольчика. Клиент должен получить сущность до взаимодействия.
        var mounted = server.computeOnServer(s -> {
            var player = s.getPlayerList().getPlayers().getFirst();
            var bunny = new Aerbunny(AetherIIEntityTypes.AERBUNNY, player.level());
            bunny.snapTo(player.blockPosition().east(), 0, 0);
            bunny.tame(player);
            if (!player.level().addFreshEntity(bunny)) throw new AssertionError("Не появился второй аэркролик");
            return new AerbunnyMountCheck(bunny.getUUID());
        });
        context.waitFor(mc -> mc.level.getEntity(mounted.id) instanceof Aerbunny bunny
                && bunny.getOwnerReference() != null && bunny.getOwnerReference().matches(mc.player), 200);
        context.runOnClient(mc -> {
            var bunny = mc.level.getEntity(mounted.id);
            mc.gameMode.interact(mc.player, bunny, new EntityHitResult(bunny, bunny.getBoundingBox().getCenter()),
                    InteractionHand.OFF_HAND);
        });
        connection.waitForServerboundPackets();
        context.waitTicks(5);
        connection.waitForClientboundPackets();
        mounted.verify(context, server, "перед выходом", failures);
        return mounted;
    }

    private boolean onHead(Player player) {
        if (!(player.level().getEntity(id) instanceof Aerbunny bunny)) return false;
        var mount = player.getAttached(AetherIIDataAttachments.AERBUNNY_MOUNT);
        return bunny.getVehicle() == player && player.getPassengers().contains(bunny)
                && bunny.getOwnerReference() != null && bunny.getOwnerReference().matches(player)
                && (player.level().isClientSide() || mount != null && mount.getMountedAerbunny() == bunny);
    }

    void verify(ClientGameTestContext context, TestDedicatedServerContext server, String phase, List<String> failures) {
        boolean serverOk = server.computeOnServer(s -> onHead(s.getPlayerList().getPlayers().getFirst()));
        boolean clientOk = context.computeOnClient(mc -> onHead(mc.player));
        if (!serverOk || !clientOk) {
            failures.add("Аэркролик на голове " + phase + " server=" + serverOk + ", client=" + clientOk);
        }
    }
}
