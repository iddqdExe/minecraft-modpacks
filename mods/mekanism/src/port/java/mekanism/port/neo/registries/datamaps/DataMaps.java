package mekanism.port.neo.registries.datamaps;

import com.google.gson.JsonParser;
import com.mojang.serialization.Codec;
import com.mojang.serialization.JsonOps;
import java.io.IOException;
import java.util.LinkedHashMap;
import java.util.Map;
import mekanism.port.neo.common.NeoForge;
import mekanism.port.neo.registries.datamaps.DataMapLoader.Table;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.RegistryOps;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.world.level.gameevent.GameEvent;
import org.jspecify.annotations.Nullable;

/**
 * Серверная загрузка data_maps по пути реестра. Завершившееся чтение заменяет все карты
 * одним присваиванием, поэтому при ошибке старое состояние сохраняется целиком.
 */
public final class DataMaps {
    private static final Map<Identifier, DataMapType<?, ?>> TYPES = new LinkedHashMap<>();
    private static volatile Map<DataMapType<?, ?>, Table<?, ?>> current = Map.of();
    public static final DataMapType<GameEvent, Integer> VIBRATION_FREQUENCIES = DataMapType.builder(
            Identifier.parse("neoforge:vibration_frequencies"), Registries.GAME_EVENT,
            Codec.intRange(1, 15).fieldOf("frequency").codec()).build();

    private DataMaps() {}

    public static void register(DataMapType<?, ?> type) {
        if (TYPES.putIfAbsent(type.file(), type) != null) {
            throw new IllegalStateException("Двойная регистрация " + type.file());
        }
    }

    /** Вызывается один раз из общей точки входа. На обоих этапах теги уже привязаны к реестрам. */
    public static void init() {
        register(VIBRATION_FREQUENCIES);
        ServerLifecycleEvents.SERVER_STARTING.register(server -> reload(server.registryAccess(), server.getResourceManager()));
        ServerLifecycleEvents.END_DATA_PACK_RELOAD.register((server, resources, success) -> {
            if (success) reload(server.registryAccess(), resources);
        });
        ServerLifecycleEvents.SERVER_STOPPED.register(server -> current = Map.of());
    }

    public static void reload(RegistryAccess registries, ResourceManager resources) {
        var next = new LinkedHashMap<DataMapType<?, ?>, Table<?, ?>>();
        for (DataMapType<?, ?> type : TYPES.values()) {
            next.put(type, read(type, registries, resources));
        }
        current = Map.copyOf(next);
        next.values().stream().map(Table::registry).distinct().forEach(registry ->
                NeoForge.EVENT_BUS.post(new DataMapsUpdatedEvent(registry)));
    }

    private static <R, T> Table<R, T> read(DataMapType<R, T> type, RegistryAccess registries, ResourceManager resources) {
        var loader = new DataMapLoader<>(type, registries.lookupOrThrow(type.registryKey()), RegistryOps.create(JsonOps.INSTANCE, registries));
        for (var layer : resources.getResourceStack(type.file())) {
            try (var reader = layer.openAsReader()) {
                loader.apply(JsonParser.parseReader(reader).getAsJsonObject());
            } catch (IOException | RuntimeException e) {
                throw new IllegalStateException("Ошибка чтения " + type.file() + " из " + layer.sourcePackId(), e);
            }
        }
        return loader.finish();
    }

    // Ключ типа всегда помещается в карту вместе с созданной для него таблицей.
    @SuppressWarnings("unchecked")
    private static <R, T> @Nullable Table<R, T> table(DataMapType<R, T> type) {
        return (Table<R, T>) current.get(type);
    }

    static <R, T> @Nullable T get(DataMapType<R, T> type, Holder<R> holder) {
        var table = table(type);
        var key = holder.unwrapKey().orElse(null);
        // Старый Holder может иметь тот же ID, что и запись нового мира.
        if (table == null || key == null || table.registry().get(key).orElse(null) != holder) return null;
        return table.values().get(key);
    }

    static <R, T> Map<ResourceKey<R>, T> values(DataMapType<R, T> type, Registry<R> registry) {
        var table = table(type);
        return table != null && table.registry() == registry ? table.values() : Map.of();
    }
}
