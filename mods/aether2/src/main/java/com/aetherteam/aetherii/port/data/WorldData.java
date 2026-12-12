package com.aetherteam.aetherii.port.data;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonPrimitive;
import com.mojang.serialization.JsonOps;
import net.minecraft.world.level.levelgen.synth.NormalNoise;

import java.util.List;

import static com.aetherteam.aetherii.port.data.ServerDataConverter.*;

/** Миграция параметров Holy Isles. Все входные значения читаются из пользовательского архива. */
final class WorldData {
    private WorldData() {}

    static JsonElement convert(String registry, JsonObject root) {
        return switch (registry) {
            case "biome" -> biome(root);
            case "carver" -> carver(root);
            case "density_function" -> walk(root, WorldData::density);
            case "noise" -> noise(root);
            case "noise_settings" -> settings(root);
            case "feature", "placed_feature", "processor_list" -> walk(root, WorldData::feature);
            case "template_pool" -> templatePool(root);
            default -> root;
        };
    }

    private static JsonObject templatePool(JsonObject pool) {
        for (var entry : pool.getAsJsonArray("elements")) {
            var element = entry.getAsJsonObject().getAsJsonObject("element");
            // Опечатка в alpha.4.2. Без исправления getOrCreate подставляет пустой шаблон.
            if (string(element, "location").equals("aether_ii:veradexain_aqueduct/small_aqueduct_01")) {
                element.addProperty("location", "aether_ii:veradexian_aqueduct/small_aqueduct_01");
            }
        }
        return pool;
    }

    private static JsonObject biome(JsonObject biome) {
        JsonObject attributes = biome.getAsJsonObject("attributes");
        JsonObject groups = biome.remove("spawners").getAsJsonObject();
        groups.entrySet().removeIf(entry -> entry.getValue().getAsJsonArray().isEmpty());
        for (var entry : groups.entrySet()) {
            for (var spawn : entry.getValue().getAsJsonArray()) {
                var mob = spawn.getAsJsonObject();
                var count = typed("minecraft:uniform");
                count.add("min_inclusive", mob.remove("minCount"));
                count.add("max_inclusive", mob.remove("maxCount"));
                mob.add("count", count);
            }
        }
        var argument = new JsonObject();
        argument.add("spawn_costs", biome.remove("spawn_costs"));
        argument.add("spawns_by_category", groups);
        var overlay = new JsonObject();
        overlay.add("argument", argument);
        overlay.addProperty("modifier", "overlay");
        attributes.add("minecraft:gameplay/natural_mob_spawns", overlay);
        attributes.add("minecraft:gameplay/creature_world_gen_spawn_probability",
                biome.has("creature_spawn_probability") ? biome.remove("creature_spawn_probability") : new JsonPrimitive(0.1));
        return biome;
    }

    private static JsonObject carver(JsonObject carver) {
        flatten(carver);
        carver.remove("replaceable");
        carver.remove("lava_level");
        rename(carver, "yScale", "room_vertical_radius_multiplier");
        var count = typed("minecraft:very_biased_to_bottom");
        count.addProperty("min_inclusive", 0);
        count.addProperty("max_inclusive", 14);
        carver.add("count", count);
        var thickness = typed("minecraft:trapezoid");
        thickness.addProperty("min", 0);
        thickness.addProperty("max", 3);
        thickness.addProperty("plateau", 1);
        carver.add("thickness", thickness);
        carver.addProperty("weird_thickness_bias", true);
        return carver;
    }

    private static JsonElement settings(JsonObject root) {
        root.remove("aquifers_enabled");
        root.remove("ore_veins_enabled");
        var noise = root.getAsJsonObject("noise");
        noise.remove("size_horizontal");
        noise.remove("size_vertical");
        var router = root.getAsJsonObject("noise_router");
        for (var key : List.of("barrier", "fluid_level_floodedness", "fluid_level_spread", "lava",
                "preliminary_surface_level", "vein_gap", "vein_ridged", "vein_toggle")) {
            router.remove(key);
        }
        var surface = typed("minecraft:interpolated");
        surface.addProperty("cell_size_xz", 16);
        surface.addProperty("cell_size_y", 1);
        surface.addProperty("input", "aether_ii:holy_isles/continents_heightmap");
        router.add("chunk_surface_level", surface);
        rename(root, "surface_rule", "material_rule");
        return walk(root, WorldData::feature);
    }

    private static JsonElement feature(JsonObject o) {
        flatten(o);
        if (o.has("Name")) {
            rename(o, "Name", "id");
            rename(o, "Properties", "properties");
            return o;
        }
        if (o.has("firstOctave") && o.has("amplitudes")) return noise(o);
        switch (string(o, "type")) {
            case "minecraft:simple_state_provider" -> { return o.get("state"); }
            case "minecraft:weighted_state_provider" -> o.addProperty("type", "minecraft:weighted");
            case "minecraft:noise_provider" -> o.addProperty("type", "minecraft:noise");
            case "minecraft:dual_noise_provider" -> o.addProperty("type", "minecraft:dual_noise");
            case "minecraft:noise_threshold_provider" -> o.addProperty("type", "minecraft:noise_threshold");
            case "minecraft:random_offset" -> {
                o.addProperty("type", "minecraft:offset");
                JsonElement horizontal = o.remove("xz_spread");
                o.add("x", horizontal);
                o.add("z", horizontal);
                rename(o, "y_spread", "y");
            }
        }
        return o;
    }

    private static void flatten(JsonObject root) {
        if (root.has("config")) {
            root.remove("config").getAsJsonObject().entrySet().forEach(e -> root.add(e.getKey(), e.getValue()));
        }
    }

    // Конвертация NormalNoise через штатный кодек 26.3. Модовый perlin_noise читает старый набор параметров.
    private static JsonElement noise(JsonObject o) {
        JsonArray amps = o.getAsJsonArray("amplitudes");
        double[] amplitudes = new double[amps.size()];
        for (int i = 0; i < amplitudes.length; i++) amplitudes[i] = Math.abs(amps.get(i).getAsDouble());
        var noise = NormalNoise.createParity(o.get("firstOctave").getAsInt(), amplitudes);
        return NormalNoise.DIRECT_CODEC.encodeStart(JsonOps.INSTANCE, noise).getOrThrow();
    }

    private static JsonElement density(JsonObject o) {
        rename(o, "argument", "input");
        if (o.has("argument1")) {
            var first = o.remove("argument1");
            var second = o.remove("argument2");
            boolean numericLeft = first.isJsonPrimitive() && first.getAsJsonPrimitive().isNumber();
            o.add("left", numericLeft ? second : first);
            o.add("right", numericLeft ? first : second);
        }
        switch (string(o, "type")) {
            case "minecraft:cache_once" -> o.addProperty("type", "minecraft:cache");
            case "minecraft:shifted_noise" -> {
                o.addProperty("type", "minecraft:noise");
                if (o.has("shift_y") && o.get("shift_y").isJsonPrimitive() && o.get("shift_y").getAsDouble() == 0) {
                    o.remove("shift_y");
                }
            }
            case "minecraft:interpolated" -> {
                o.addProperty("cell_size_xz", 8);
                o.addProperty("cell_size_y", 4);
            }
            case "minecraft:y_clamped_gradient" -> {
                o.addProperty("type", "minecraft:gradient");
                o.addProperty("axis", "y");
                rename(o, "from_y", "from_coordinate");
                rename(o, "to_y", "to_coordinate");
            }
            case "minecraft:weird_scaled_sampler" -> { return scaledSampler(o); }
        }
        return o;
    }

    // Два старых режима RarityValueMapper теперь выражаются через интервалы.
    private static JsonObject scaledSampler(JsonObject sampler) {
        boolean cave = switch (string(sampler, "rarity_value_mapper")) {
            case "type_1" -> false;
            case "type_2" -> true;
            default -> throw new IllegalArgumentException("Неизвестный режим выборки шума");
        };
        var thresholds = new JsonArray();
        for (double t : cave ? new double[]{-0.75, -0.5, 0.5, 0.75} : new double[]{-0.5, 0, 0.5}) {
            thresholds.add(t);
        }
        var functions = new JsonArray();
        for (double scale : cave ? new double[]{0.5, 0.75, 1, 2, 3} : new double[]{0.75, 1, 1.5, 2}) {
            var noise = typed("minecraft:noise");
            noise.add("noise", sampler.get("noise"));
            noise.addProperty("xz_scale", 1 / scale);
            noise.addProperty("y_scale", 1 / scale);
            var mul = typed("minecraft:mul");
            mul.addProperty("left", scale);
            mul.add("right", noise);
            functions.add(mul);
        }
        var interval = typed("minecraft:interval_select");
        interval.add("functions", functions);
        interval.add("thresholds", thresholds);
        interval.add("input", sampler.get("input"));
        var result = typed("minecraft:abs");
        result.add("input", interval);
        return result;
    }
}
