package rearth.oritech.port.neo.registries.datamaps;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.logging.LogUtils;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.fabricmc.fabric.api.event.lifecycle.v1.CommonLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.fabricmc.fabric.api.resource.v1.ResourceLoader;
import net.fabricmc.fabric.api.resource.v1.reloader.SimpleReloadListener;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.resources.PreparableReloadListener;
import net.minecraft.server.packs.resources.ResourceManager;
import org.slf4j.Logger;

/**
 * Загрузка и синхронизация data maps Oritech (перенесено из порта Powah) — замена RegisterDataMapTypesEvent и data maps NeoForge.
 */
public final class DataMaps {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final List<DataMapType<?, ?>> TYPES = new ArrayList<>();

    private DataMaps() {
    }

    public static void register(DataMapType<?, ?> type) {
        TYPES.add(type);
    }

    public static void init(Identifier listenerId) {
        ResourceLoader.get(PackType.SERVER_DATA).registerReloadListener(listenerId, new Listener());
        // Теги привязываются к реестрам отдельно от нашей загрузки: после них пересчитываем раскрытие тегов.
        CommonLifecycleEvents.TAGS_LOADED.register((registries, client) -> {
            if (!client) {
                TYPES.forEach(DataMapType::markDirty);
            }
        });
        PayloadTypeRegistry.clientboundPlay().register(DataMapSyncPayload.TYPE, DataMapSyncPayload.STREAM_CODEC);
        ServerLifecycleEvents.SYNC_DATA_PACK_CONTENTS.register((player, joined) -> ServerPlayNetworking.send(player, createSyncPayload()));
    }

    public static DataMapSyncPayload createSyncPayload() {
        var maps = new HashMap<String, net.minecraft.nbt.Tag>();
        for (var type : TYPES) {
            maps.put(type.syncKey(), type.encodeForSync());
        }
        return new DataMapSyncPayload(maps);
    }

    /** На клиенте, подключённом к чужому серверу. */
    public static void applySync(DataMapSyncPayload payload) {
        for (var type : TYPES) {
            var tag = payload.maps().get(type.syncKey());
            if (tag != null) {
                type.applySynced(tag);
            }
        }
    }

    static Map<DataMapType<?, ?>, List<JsonObject>> readFiles(ResourceManager resourceManager) {
        var result = new LinkedHashMap<DataMapType<?, ?>, List<JsonObject>>();
        for (var type : TYPES) {
            var files = new ArrayList<JsonObject>();
            for (var resource : resourceManager.getResourceStack(type.fileLocation())) {
                try (var reader = resource.openAsReader()) {
                    files.add(JsonParser.parseReader(reader).getAsJsonObject());
                } catch (Exception e) {
                    LOGGER.error("Failed to read data map {} from pack {}", type.fileLocation(), resource.sourcePackId(), e);
                }
            }
            result.put(type, files);
        }
        return result;
    }

    private static final class Listener extends SimpleReloadListener<Map<DataMapType<?, ?>, List<JsonObject>>> {
        @Override
        protected Map<DataMapType<?, ?>, List<JsonObject>> prepare(PreparableReloadListener.SharedState state) {
            return readFiles(state.resourceManager());
        }

        @Override
        protected void apply(Map<DataMapType<?, ?>, List<JsonObject>> files, PreparableReloadListener.SharedState state) {
            files.forEach((type, jsons) -> {
                type.beginReload();
                for (var json : jsons) {
                    try {
                        type.applyFile(json);
                    } catch (RuntimeException e) {
                        LOGGER.error("Skipping invalid data map file for {}: {}", type.fileLocation(), e.getMessage());
                    }
                }
            });
        }
    }
}
