package com.aetherteam.cumulus.client.events;

import com.aetherteam.cumulus.events.CancellableCallback;
import com.mojang.blaze3d.vertex.PoseStack;
import net.fabricmc.fabric.api.event.Event;
import net.fabricmc.fabric.api.event.EventFactory;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.player.AvatarRenderer;
import net.minecraft.world.entity.player.Player;

public class PlayerRenderEvents {
    public static final Event<PreMain> BEFORE_RENDER = EventFactory.createArrayBacked(PreMain.class, invokers -> (player, renderer, partialTick, poseStack, submitNodeCollector, callback) -> {
        for (var invoker : invokers) invoker.beforeRendering(player, renderer, partialTick, poseStack, submitNodeCollector, callback);
    });

    public interface PreMain {
        void beforeRendering(Player player, AvatarRenderer renderer, float partialTick, PoseStack poseStack, SubmitNodeCollector submitNodeCollector, CancellableCallback callback);
    }
}
