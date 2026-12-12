package com.aetherteam.aetherii.port.data;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.google.gson.JsonPrimitive;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtAccounter;
import net.minecraft.nbt.NbtIo;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Function;

/** Схемы данных официальной alpha.4.2 → 26.3. Исходный архив не изменяется. */
public final class ServerDataConverter {
    private static volatile Map<String, Integer> recipePriorities = Map.of();
    private ServerDataConverter() {}

    public static Map<String, Integer> recipePriorities() {
        return recipePriorities;
    }

    public static Map<String, byte[]> convert(Map<String, byte[]> input) throws IOException {
        Map<String, byte[]> output = new LinkedHashMap<>();
        Map<String, Integer> priorities = new LinkedHashMap<>();
        for (var entry : input.entrySet()) {
            String path = entry.getKey();
            byte[] data = entry.getValue();
            if (!path.startsWith("data/")) continue;
            try {
                switch (path) {
                    // Топливо и компост переведены на компоненты в AetherIIFuelsAndCompostables.
                    case "data/neoforge/data_maps/item/furnace_fuels.json" -> { continue; }
                    case "data/neoforge/data_maps/item/compostables.json" -> {
                        JsonObject items = json(data).getAsJsonObject("values");
                        double chance = items.getAsJsonObject("aether_ii:skyroot_leaf_pile").get("chance").getAsDouble();
                        output.put("data/aether_ii/context_int_provider/compostable/very_low.json", bytes(compost(chance)));
                        continue;
                    }
                    case "data/neoforge/recipe_priorities.json" -> {
                        json(data).getAsJsonObject("entries").entrySet()
                                .forEach(e -> priorities.put(e.getKey(), e.getValue().getAsInt()));
                        continue;
                    }
                    case "data/aether_ii/tags/item/tools/gliders.json" ->
                            output.put("data/aether_ii/tags/item/no_combine_repair.json", tag("#aether_ii:tools/gliders"));
                    case "data/aether_ii/tags/item/arilum_lantern.json", "data/aether_ii/tags/block/arilum_lantern.json" -> {
                        // В alpha.4.2 розовая шерсть попала в оба тега фонарей и открыла 15 лишних крафтов.
                        var tag = json(data);
                        var values = tag.getAsJsonArray("values");
                        int pink = values.asList().indexOf(new JsonPrimitive("aether_ii:pink_cloudwool"));
                        if (pink >= 0) {
                            values.set(pink, new JsonPrimitive("aether_ii:pink_arilum_lantern"));
                            data = bytes(tag);
                        }
                    }
                    case "data/aether_ii/loot_modifiers/double_drops.json" -> {
                        var index = new JsonObject();
                        index.add("entries", array(json(data).get("type")));
                        index.addProperty("replace", false);
                        output.put("data/aether_ii/loot_modifiers/global_loot_modifiers.json", bytes(index));
                    }
                }
                String target = path.replace("data/neoforge/tags/", "data/c/tags/")
                        .replace("/worldgen/configured_feature/", "/worldgen/feature/")
                        .replace("/worldgen/configured_carver/", "/worldgen/carver/")
                        .replace("/convertable_to_mud.json", "/convertible_to_mud.json");
                if (target.startsWith("data/neoforge/")) throw new IOException("Неизвестный ресурс NeoForge");
                if (output.putIfAbsent(target, convertFile(target, data)) != null) {
                    throw new IOException("Повторяющийся путь " + target);
                }
            } catch (RuntimeException | IOException e) {
                throw new IOException("Ошибка преобразования " + path, e);
            }
        }
        // Передаём снимок целиком, только когда все файлы успешно разобраны.
        if (input.containsKey("data/neoforge/recipe_priorities.json")) recipePriorities = Map.copyOf(priorities);
        return output;
    }

    private static byte[] convertFile(String path, byte[] input) throws IOException {
        if (path.endsWith(".nbt")) return structure(input);
        if (!path.endsWith(".json") || !path.startsWith("data/aether_ii/")) return input;
        String[] parts = path.split("/", 5);
        switch (parts[2]) {
            case "worldgen" -> { return bytes(WorldData.convert(parts[3], json(input))); }
            case "dimension_type" -> {
                JsonObject dimension = json(input);
                JsonObject attributes = dimension.getAsJsonObject("attributes");
                attributes.keySet().removeIf(k -> k.startsWith("neoforge:custom_"));
                // Своя отрисовка облаков Holy Isles вместо второго ванильного слоя.
                attributes.addProperty("minecraft:visual/cloud_color", "#00000000");
                return bytes(dimension);
            }
            case "loot_table" -> { return bytes(GameplayData.loot(json(input))); }
            case "advancement" -> { return bytes(GameplayData.advancement(json(input))); }
            case "recipe" -> { return bytes(GameplayData.recipe(json(input))); }
            default -> { return input; }
        }
    }

    // Оставляем палитру шаблона и DataVersion для DFU. Меняется только частное поле мода.
    private static byte[] structure(byte[] input) throws IOException {
        var tag = NbtIo.readCompressed(new ByteArrayInputStream(input), NbtAccounter.create(64L << 20));
        boolean changed = false;
        for (var block : tag.getListOrEmpty("blocks")) {
            if (!(block instanceof CompoundTag compound) || !(compound.get("nbt") instanceof CompoundTag be)
                    || !(be.get("copy_state") instanceof CompoundTag state) || !state.contains("Name")) continue;
            var id = state.remove("Name");
            if (state.contains("Properties")) {
                state.put("id", id);
                state.put("properties", state.remove("Properties"));
            } else {
                be.put("copy_state", id);
            }
            changed = true;
        }
        if (!changed) return input;
        var output = new ByteArrayOutputStream();
        NbtIo.writeCompressed(tag, output);
        return output.toByteArray();
    }

    private static JsonObject compost(double chance) {
        int successes = (int) Math.round(1000 * chance);
        var empty = typed("minecraft:match_block");
        empty.addProperty("blocks", "minecraft:composter");
        var state = new JsonObject();
        state.addProperty("level", "0");
        empty.add("state", state);
        var first = new JsonObject();
        first.add("condition", empty);
        first.addProperty("value", 1);
        var chanceProvider = typed("minecraft:weighted_list");
        chanceProvider.add("distribution", array(weighted(1, successes), weighted(0, 1000 - successes)));
        var provider = typed("minecraft:number_dispatcher");
        provider.add("cases", array(first));
        provider.add("default", chanceProvider);
        return provider;
    }

    private static JsonObject weighted(int value, int weight) {
        var entry = new JsonObject();
        entry.addProperty("data", value);
        entry.addProperty("weight", weight);
        return entry;
    }

    private static byte[] tag(String id) {
        JsonObject tag = new JsonObject();
        tag.add("values", array(new JsonPrimitive(id)));
        return bytes(tag);
    }

    private static JsonObject json(byte[] bytes) {
        return JsonParser.parseString(new String(bytes, StandardCharsets.UTF_8)).getAsJsonObject();
    }

    private static byte[] bytes(JsonElement json) {
        return json.toString().getBytes(StandardCharsets.UTF_8);
    }

    static JsonArray array(JsonElement... elements) {
        var result = new JsonArray();
        for (var element : elements) result.add(element);
        return result;
    }

    static JsonObject typed(String type) {
        var result = new JsonObject();
        result.addProperty("type", type);
        return result;
    }

    static void rename(JsonObject o, String from, String to) {
        if (o.has(from)) o.add(to, o.remove(from));
    }

    static String string(JsonObject o, String name) {
        return o.has(name) && o.get(name).isJsonPrimitive() ? o.get(name).getAsString() : "";
    }

    static JsonElement walk(JsonElement node, Function<JsonObject, JsonElement> transform) {
        if (node.isJsonObject()) {
            var object = node.getAsJsonObject();
            for (var entry : object.entrySet()) {
                entry.setValue(walk(entry.getValue(), transform));
            }
            return transform.apply(object);
        }
        if (node.isJsonArray()) {
            var values = node.getAsJsonArray();
            for (int i = 0; i < values.size(); i++) values.set(i, walk(values.get(i), transform));
        }
        return node;
    }
}
