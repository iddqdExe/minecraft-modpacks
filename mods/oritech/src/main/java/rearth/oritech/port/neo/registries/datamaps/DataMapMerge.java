package rearth.oritech.port.neo.registries.datamaps;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.mojang.serialization.Codec;
import com.mojang.serialization.JsonOps;
import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.function.Predicate;
import net.minecraft.resources.Identifier;

/**
 * Слияние файлов data_maps в формате NeoForge, без привязки к игре.
 * Поддерживается: {@code replace}, {@code values} (ключ — id или {@code #тег}), {@code remove} (список id/тегов).
 * Файлы подаются в порядке датапаков: поздний переопределяет ранний. Теги раскрываются в {@link #resolve}.
 */
public final class DataMapMerge<T> {
    private final Codec<T> codec;
    private final List<Op<T>> ops = new ArrayList<>();

    public DataMapMerge(Codec<T> codec) {
        this.codec = codec;
    }

    /**
     * Добавляет один файл. При ошибке разбора бросает IllegalArgumentException, и файл не применяется целиком.
     */
    public void applyFile(JsonObject json) {
        var fileOps = new ArrayList<Op<T>>();
        if (json.has("values")) {
            for (Map.Entry<String, JsonElement> e : json.getAsJsonObject("values").entrySet()) {
                var value = codec.parse(JsonOps.INSTANCE, e.getValue())
                        .getOrThrow(msg -> new IllegalArgumentException("Bad value for " + e.getKey() + ": " + msg));
                fileOps.add(new Op<>(Target.parse(e.getKey()), value));
            }
        }
        if (json.has("remove")) {
            for (JsonElement e : json.getAsJsonArray("remove")) {
                fileOps.add(new Op<>(Target.parse(e.getAsString()), null));
            }
        }
        if (json.has("replace") && json.get("replace").getAsBoolean()) {
            ops.clear();
        }
        ops.addAll(fileOps);
    }

    public void clear() {
        ops.clear();
    }

    /**
     * Раскрывает теги и собирает итоговую карту.
     *
     * @param tagMembers члены тега по его id
     * @param exists     есть ли такой id в реестре; неизвестные id пропускаются (данные для отсутствующих модов)
     */
    public Map<Identifier, T> resolve(Function<Identifier, Collection<Identifier>> tagMembers, Predicate<Identifier> exists) {
        var result = new LinkedHashMap<Identifier, T>();
        for (var op : ops) {
            Collection<Identifier> ids = op.target.tag ? tagMembers.apply(op.target.id) : List.of(op.target.id);
            for (var id : ids) {
                if (!exists.test(id)) {
                    continue;
                }
                if (op.value == null) {
                    result.remove(id);
                } else {
                    result.put(id, op.value);
                }
            }
        }
        return result;
    }

    private record Target(Identifier id, boolean tag) {
        static Target parse(String key) {
            if (key.startsWith("#")) {
                return new Target(Identifier.parse(key.substring(1)), true);
            }
            return new Target(Identifier.parse(key), false);
        }
    }

    /** value == null означает удаление. */
    private record Op<T>(Target target, T value) {
    }
}
