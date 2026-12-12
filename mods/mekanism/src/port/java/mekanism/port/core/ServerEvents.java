package mekanism.port.core;

import mekanism.common.lib.inventory.personalstorage.PersonalStorageManager;
import mekanism.common.lib.multiblock.MultiblockManager;
import mekanism.common.lib.radiation.MeltdownLevelData;
import mekanism.common.lib.radiation.PlayerExposure;
import mekanism.common.lib.transmitter.TransmitterNetworkRegistry;
import mekanism.common.world.QueuedRegenLevelData;
import mekanism.port.neo.common.NeoForge;
import mekanism.port.neo.event.OnDatapackSyncEvent;
import mekanism.port.neo.event.RegisterCommandsEvent;
import mekanism.port.neo.event.TagsUpdatedEvent;
import mekanism.port.neo.event.entity.EntityJoinLevelEvent;
import mekanism.port.neo.event.entity.living.LivingDeathEvent;
import mekanism.port.neo.event.entity.player.PlayerEvent;
import mekanism.port.neo.event.level.ChunkEvent;
import mekanism.port.neo.event.level.ChunkTicketLevelUpdatedEvent;
import mekanism.port.neo.event.level.LevelEvent;
import mekanism.port.neo.event.server.ServerStartedEvent;
import mekanism.port.neo.event.server.ServerStoppedEvent;
import mekanism.port.neo.event.tick.LevelTickEvent;
import mekanism.port.neo.event.tick.PlayerTickEvent;
import mekanism.port.neo.event.tick.ServerTickEvent;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.entity.event.v1.ServerEntityLevelChangeEvents;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.CommonLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerChunkEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLevelEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.EntityTrackingEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.server.level.ChunkLevel;

final class ServerEvents {
    private ServerEvents() {}

    static void register() {
        var bus = NeoForge.EVENT_BUS;
        bus.register(QueuedRegenLevelData.class);
        bus.register(TransmitterNetworkRegistry.class);
        bus.register(PersonalStorageManager.class);
        bus.register(PlayerExposure.class);
        bus.register(MeltdownLevelData.class);
        bus.register(MultiblockManager.class);

        CommandRegistrationCallback.EVENT.register((dispatcher, context, environment) ->
                bus.post(new RegisterCommandsEvent(dispatcher, context)));
        CommonLifecycleEvents.TAGS_LOADED.register((access, client) -> bus.post(new TagsUpdatedEvent(access, client)));
        ServerLifecycleEvents.SERVER_STARTED.register(server -> bus.post(new ServerStartedEvent(server)));
        ServerLifecycleEvents.SERVER_STOPPED.register(server -> bus.post(new ServerStoppedEvent(server)));
        ServerLevelEvents.LOAD.register((server, level) -> bus.post(new LevelEvent.Load(level)));
        ServerLevelEvents.UNLOAD.register((server, level) -> bus.post(new LevelEvent.Unload(level)));
        ServerChunkEvents.CHUNK_LOAD.register((level, chunk, fresh) -> bus.post(new ChunkEvent.Load(level, chunk, fresh)));
        ServerChunkEvents.CHUNK_UNLOAD.register((level, chunk) -> bus.post(new ChunkEvent.Unload(level, chunk)));
        ServerChunkEvents.FULL_CHUNK_STATUS_CHANGE.register((level, chunk, previous, current) ->
                bus.post(new ChunkTicketLevelUpdatedEvent(level, chunk.getPos().pack(),
                        ChunkLevel.byStatus(previous), ChunkLevel.byStatus(current))));
        ServerTickEvents.START_SERVER_TICK.register(server -> bus.post(new ServerTickEvent.Pre(server)));
        ServerTickEvents.END_SERVER_TICK.register(server -> bus.post(new ServerTickEvent.Post(server)));
        ServerTickEvents.END_LEVEL_TICK.register(level -> {
            for (var player : level.players()) bus.post(new PlayerTickEvent.Post(player));
            bus.post(new LevelTickEvent.Post(level, level.getServer().haveTime()));
        });
        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> {
            bus.post(new OnDatapackSyncEvent(server.getPlayerList(), handler.player));
            bus.post(new PlayerEvent.PlayerLoggedInEvent(handler.player));
        });
        ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> bus.post(new PlayerEvent.PlayerLoggedOutEvent(handler.player)));
        ServerEntityLevelChangeEvents.AFTER_PLAYER_CHANGE_LEVEL.register((player, before, after) ->
                bus.post(new PlayerEvent.PlayerChangedDimensionEvent(player)));
        ServerPlayerEvents.AFTER_RESPAWN.register((before, after, alive) -> bus.post(new PlayerEvent.PlayerRespawnEvent(after)));
        EntityTrackingEvents.START_TRACKING.register((target, player) -> bus.post(new PlayerEvent.StartTracking(player, target)));
        ServerLivingEntityEvents.AFTER_DEATH.register((entity, source) -> bus.post(new LivingDeathEvent(entity, source)));
        ServerEntityEvents.ENTITY_LOAD.register((entity, level) -> bus.post(new EntityJoinLevelEvent(entity, level)));
    }
}
