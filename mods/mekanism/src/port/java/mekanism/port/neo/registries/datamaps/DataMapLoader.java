package mekanism.port.neo.registries.datamaps;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.mojang.datafixers.util.Either;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.BiConsumer;
import net.fabricmc.fabric.api.resource.conditions.v1.ResourceCondition;
import net.fabricmc.fabric.api.resource.conditions.v1.ResourceConditions;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.RegistryOps;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.TagKey;
import net.minecraft.util.GsonHelper;
import org.jspecify.annotations.Nullable;

/** Разбор всех слоёв одной карты, от наименьшего приоритета к наибольшему. */
final class DataMapLoader<R, T> {
    record Table<R, T>(Registry<R> registry, Map<ResourceKey<R>, T> values) {
        @Nullable T get(Holder<R> holder) {
            var key = holder.unwrapKey().orElse(null);
            // Старый Holder может иметь тот же ID, что и запись нового мира.
            if (key == null || registry.get(key).orElse(null) != holder) return null;
            return values.get(key);
        }
    }
    private record Entry<R, T>(Either<TagKey<R>, ResourceKey<R>> source, T value) {}

    private final DataMapType<R, T> type;
    private final Registry<R> registry;
    private final RegistryOps<JsonElement> ops;
    private final Map<ResourceKey<R>, Entry<R, T>> entries = new LinkedHashMap<>();

    DataMapLoader(DataMapType<R, T> type, Registry<R> registry, RegistryOps<JsonElement> ops) {
        this.type = type;
        this.registry = registry;
        this.ops = ops;
    }

    // Изменения replace, values и remove становятся видны вместе, только после разбора всего слоя.
    DataMapLoader<R, T> withLayer(JsonObject layer) {
        var next = new DataMapLoader<>(type, registry, ops);
        next.entries.putAll(entries);
        next.apply(layer);
        return next;
    }

    private void apply(JsonObject layer) {
        if (layer.has(ResourceConditions.CONDITIONS_KEY)) {
            var condition = ResourceCondition.CONDITION_CODEC.parse(ops, layer.get(ResourceConditions.CONDITIONS_KEY)).getOrThrow();
            if (!condition.test(ops::getter)) return;
        }
        var values = GsonHelper.getAsJsonObject(layer, "values");
        if (replaces(layer)) entries.clear();
        values.asMap().forEach(this::add);

        // Удаления идут после добавлений того же слоя, позволяя исключить часть тега.
        if (layer.has("remove")) {
            var removals = layer.get("remove");
            if (removals.isJsonArray()) {
                for (var target : removals.getAsJsonArray()) {
                    if (target.isJsonObject()) {
                        var partial = target.getAsJsonObject();
                        subtract(targetName(partial.get("key")), partial.get("remover"));
                    } else {
                        expand(targetName(target), (key, source) -> entries.remove(key));
                    }
                }
            } else {
                removals.getAsJsonObject().asMap().forEach(this::subtract);
            }
        }
    }

    private static String targetName(JsonElement target) {
        if (target == null || !target.isJsonPrimitive() || !target.getAsJsonPrimitive().isString()) {
            throw new IllegalArgumentException("Для удаления нужен ID или тег");
        }
        return target.getAsString();
    }

    private static boolean replaces(JsonObject object) {
        if (!object.has("replace")) return false;
        if (!object.getAsJsonPrimitive("replace").isBoolean()) throw new IllegalArgumentException("Ожидается логический replace");
        return object.get("replace").getAsBoolean();
    }

    private void expand(String name, BiConsumer<ResourceKey<R>, Either<TagKey<R>, ResourceKey<R>>> consumer) {
        if (name.startsWith("#")) {
            var tag = TagKey.create(type.registryKey(), Identifier.parse(name.substring(1)));
            for (var holder : registry.getTagOrEmpty(tag)) consumer.accept(holder.unwrapKey().orElseThrow(), Either.left(tag));
        } else {
            var key = ResourceKey.create(type.registryKey(), Identifier.parse(name));
            if (!registry.containsKey(key)) {
                com.mojang.logging.LogUtils.getLogger().error("Неизвестный ключ {} в карте данных {}", key, type.file());
                return;
            }
            consumer.accept(key, Either.right(key));
        }
    }

    private void add(String target, JsonElement raw) {
        boolean wrapped = raw.isJsonObject() && raw.getAsJsonObject().has("value");
        boolean replace = wrapped && replaces(raw.getAsJsonObject());
        var value = type.codec().parse(ops, wrapped ? raw.getAsJsonObject().get("value") : raw).getOrThrow();
        expand(target, (key, source) -> {
            var previous = entries.get(key);
            var merged = previous == null || replace ? value :
                    type.merger.merge(registry, previous.source(), previous.value(), source, value);
            entries.put(key, new Entry<>(source, merged));
        });
    }

    private void subtract(String target, JsonElement raw) {
        if (type.remover == null) throw new IllegalArgumentException("Карта " + type.id() + " не поддерживает частичное удаление");
        if (raw == null) throw new IllegalArgumentException("Не задан remover для " + target);
        var remover = type.remover.parse(ops, raw).getOrThrow();
        expand(target, (key, source) -> entries.computeIfPresent(key, (k, entry) ->
                remover.remove(entry.value(), registry, entry.source(), registry.getValueOrThrow(key))
                        .map(value -> new Entry<>(entry.source(), value)).orElse(null)));
    }

    Table<R, T> finish() {
        var values = new LinkedHashMap<ResourceKey<R>, T>();
        entries.forEach((key, entry) -> values.put(key, entry.value()));
        return new Table<>(registry, Map.copyOf(values));
    }
}
