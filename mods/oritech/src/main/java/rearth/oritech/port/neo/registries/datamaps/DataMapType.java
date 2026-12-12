package rearth.oritech.port.neo.registries.datamaps;

import com.google.gson.JsonObject;
import com.mojang.serialization.Codec;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Map;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.TagKey;
import org.jspecify.annotations.Nullable;

/**
 * Data map в духе NeoForge для Fabric-порта: значение на элемент встроенного реестра, читается из
 * {@code data/<ns>/data_maps/<реестр>/<имя>.json} и синхронизируется с клиентом.
 * Теги раскрываются лениво, при первом запросе после загрузки: к этому моменту они уже привязаны к реестру.
 */
public final class DataMapType<R, T> {
    private final Identifier id;
    private final ResourceKey<? extends Registry<R>> registryKey;
    private final Codec<T> codec;
    private final Codec<Map<Identifier, T>> syncCodec;
    private final DataMapMerge<T> merge;
    private Map<Identifier, T> values = Map.of();
    private boolean dirty;

    private DataMapType(Identifier id, ResourceKey<? extends Registry<R>> registryKey, Codec<T> codec, Codec<T> networkCodec) {
        this.id = id;
        this.registryKey = registryKey;
        this.codec = codec;
        this.syncCodec = Codec.unboundedMap(Identifier.CODEC, networkCodec);
        this.merge = new DataMapMerge<>(codec);
    }

    public static <R, T> Builder<R, T> builder(Identifier id, ResourceKey<? extends Registry<R>> registryKey, Codec<T> codec) {
        return new Builder<>(id, registryKey, codec);
    }

    public Identifier id() {
        return id;
    }

    public ResourceKey<? extends Registry<R>> registryKey() {
        return registryKey;
    }

    /** Ключ типа для синхронизации: одно имя может быть у карт разных реестров (heat_source). */
    public String syncKey() {
        return registryKey.identifier() + "|" + id;
    }

    /** Путь файла внутри data/, как в NeoForge: data_maps/[ns/]реестр/имя.json. */
    public Identifier fileLocation() {
        var registryId = registryKey.identifier();
        var registryPath = registryId.getNamespace().equals(Identifier.DEFAULT_NAMESPACE)
                ? registryId.getPath()
                : registryId.getNamespace() + "/" + registryId.getPath();
        return id.withPath("data_maps/" + registryPath + "/" + id.getPath() + ".json");
    }

    public synchronized void beginReload() {
        merge.clear();
        values = Map.of();
        dirty = true;
    }

    public synchronized void applyFile(JsonObject json) {
        merge.applyFile(json);
        dirty = true;
    }

    /** Теги изменились: пересчитать при следующем запросе. */
    public synchronized void markDirty() {
        dirty = true;
    }

    @Nullable
    public T get(R value) {
        var key = registry().getKey(value);
        return key == null ? null : get(key);
    }

    @Nullable
    public T get(Holder<R> holder) {
        return holder.unwrapKey().map(key -> get(key.identifier())).orElse(null);
    }

    @Nullable
    public synchronized T get(Identifier key) {
        if (dirty) {
            values = Map.copyOf(merge.resolve(this::tagMembers, registry()::containsKey));
            dirty = false;
        }
        return values.get(key);
    }

    /** Все значения, как Registry#getDataMap в NeoForge (для JEI и подсказок). */
    public synchronized Map<ResourceKey<R>, T> asMap() {
        get(id); // раскрыть теги
        var result = new java.util.LinkedHashMap<ResourceKey<R>, T>();
        values.forEach((key, value) -> result.put(ResourceKey.create(registryKey, key), value));
        return result;
    }

    public synchronized Tag encodeForSync() {
        get(id); // раскрыть теги до отправки
        return syncCodec.encodeStart(NbtOps.INSTANCE, values).getOrThrow();
    }

    /** На клиенте: значения от сервера, теги уже раскрыты. */
    public synchronized void applySynced(Tag tag) {
        values = Map.copyOf(syncCodec.parse(NbtOps.INSTANCE, tag).getOrThrow());
        dirty = false;
    }

    @SuppressWarnings("unchecked")
    private Registry<R> registry() {
        var registry = (Registry<R>) BuiltInRegistries.REGISTRY.getValue(registryKey.identifier());
        if (registry == null) {
            throw new IllegalStateException("Data map " + id + " needs built-in registry " + registryKey.identifier());
        }
        return registry;
    }

    private Collection<Identifier> tagMembers(Identifier tagId) {
        var result = new ArrayList<Identifier>();
        for (var holder : registry().getTagOrEmpty(TagKey.create(registryKey, tagId))) {
            holder.unwrapKey().ifPresent(key -> result.add(key.identifier()));
        }
        return result;
    }

    public Codec<T> codec() {
        return codec;
    }

    public static final class Builder<R, T> {
        private final Identifier id;
        private final ResourceKey<? extends Registry<R>> registryKey;
        private final Codec<T> codec;
        private Codec<T> networkCodec;

        private Builder(Identifier id, ResourceKey<? extends Registry<R>> registryKey, Codec<T> codec) {
            this.id = id;
            this.registryKey = registryKey;
            this.codec = codec;
            this.networkCodec = codec;
        }

        /** Как в NeoForge. Флаг mandatory не нужен: без Oritech клиент к серверу всё равно не подключится. */
        public Builder<R, T> synced(Codec<T> networkCodec, boolean mandatory) {
            this.networkCodec = networkCodec;
            return this;
        }

        public DataMapType<R, T> build() {
            return new DataMapType<>(id, registryKey, codec, networkCodec);
        }
    }
}
