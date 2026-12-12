package com.aetherteam.nitrogen.client;

import com.aetherteam.nitrogen.client.renderer.BlockStateRenderer;
import com.aetherteam.nitrogen.client.renderer.FluidStateRenderer;
import com.aetherteam.nitrogen.event.listeners.TooltipListeners;
import com.aetherteam.nitrogen.network.packet.clientbound.UpdateUserInfoPacket;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.PictureInPictureRendererRegistry;

public class NitrogenClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        ClientPlayNetworking.registerGlobalReceiver(UpdateUserInfoPacket.TYPE, UpdateUserInfoPacket::execute);
        TooltipListeners.init();

        PictureInPictureRendererRegistry.register(context -> new BlockStateRenderer());
        PictureInPictureRendererRegistry.register(context -> new FluidStateRenderer());
    }
}
