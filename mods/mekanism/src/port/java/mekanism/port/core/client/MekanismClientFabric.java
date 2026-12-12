package mekanism.port.core.client;

import mekanism.client.MekanismClient;
import mekanism.client.gui.machine.GuiMetallurgicInfuser;
import mekanism.common.Mekanism;
import mekanism.common.recipe.MekanismRecipeType;
import mekanism.common.tile.base.TileEntityUpdateable;
import mekanism.common.registries.MekanismContainerTypes;
import mekanism.port.core.RecipeSerializersPayload;
import mekanism.port.neo.client.network.ClientPayloadHandlers;
import net.fabricmc.fabric.api.client.networking.v1.ClientConfigurationNetworking;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.recipe.v1.sync.ClientRecipeSynchronizedEvent;
import net.minecraft.client.gui.screens.MenuScreens;

public final class MekanismClientFabric implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        ClientPayloadHandlers.registerAll();
        ClientConfigurationNetworking.registerGlobalReceiver(RecipeSerializersPayload.TYPE,
                (payload, context) -> payload.enableKnownSerializers());
        net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientBlockEntityEvents.BLOCK_ENTITY_LOAD.register((tile, level) -> {
            if (tile instanceof TileEntityUpdateable updateable) updateable.onLoad();
        });
        var ticks = new mekanism.client.ClientTickHandler();
        mekanism.port.neo.common.ItemHooks.clientRegistries(() -> {
            var level = MekanismClient.tryGetClientWorld();
            return level == null ? null : level.registryAccess();
        });
        mekanism.port.neo.common.NeoForge.EVENT_BUS.register(mekanism.client.sound.SoundHandler.class);
        net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents.START_CLIENT_TICK.register(client -> ticks.onTick());
        net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientEntityEvents.ENTITY_LOAD.register((entity, level) ->
                ticks.onStartTracking(new mekanism.port.neo.event.entity.EntityJoinLevelEvent(entity, level)));
        net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry.addLast(Mekanism.rl("status"),
                mekanism.client.render.hud.MekanismStatusOverlay.INSTANCE);
        mekanism.client.render.MekanismRenderPipelines.registerPipelines();
        mekanism.client.key.MekanismKeyHandler.registerKeybindings();
        // Временно отключено до переноса 27 расширений RecipeBookType.
        Mekanism.hooks.recipeBookDisabledChecks.add(() -> true);
        MenuScreens.register(MekanismContainerTypes.METALLURGIC_INFUSER.value(), GuiMetallurgicInfuser::new);
        ClientPlayConnectionEvents.JOIN.register((handler, sender, client) -> MekanismClient.onJoinServer(handler.getConnection()));
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> {
            Lightning.reset();
            MekanismClient.onLeaveServer();
            mekanism.port.ChemicalLifecycle.disconnect();
        });
        ClientRecipeSynchronizedEvent.EVENT.register((client, recipes) -> MekanismRecipeType.clearCache());
    }
}
