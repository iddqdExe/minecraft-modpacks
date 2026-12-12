package com.aetherteam.aetherii.port.data;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonPrimitive;

import static com.aetherteam.aetherii.port.data.ServerDataConverter.*;

final class GameplayData {
    private GameplayData() {}

    static JsonElement recipe(JsonObject recipe) {
        String category = string(recipe, "category");
        if (category.equals("misc")
                || (category.equals("restoration") && string(recipe, "type").equals("aether_ii:hourglass_restoring"))
                || (category.equals("items") && string(recipe, "type").equals("aether_ii:alkahest_purification"))) {
            recipe.remove("category"); // значения по умолчанию в соответствующих кодеках
        }
        return walk(recipe, o -> {
            if (o.has("neoforge:ingredient_type")) {
                if (!string(o, "neoforge:ingredient_type").equals("neoforge:components")) {
                    throw new IllegalArgumentException("Неизвестный тип ингредиента NeoForge");
                }
                o.remove("neoforge:ingredient_type");
                o.addProperty("fabric:type", "fabric:components");
                rename(o, "items", "base");
            }
            return o;
        });
    }

    static JsonElement advancement(JsonObject advancement) {
        for (var entry : advancement.getAsJsonObject("criteria").entrySet()) {
            JsonObject criterion = entry.getValue().getAsJsonObject();
            if (!criterion.has("conditions")) continue;
            JsonObject c = criterion.getAsJsonObject("conditions");
            switch (string(criterion, "trigger")) {
                case "minecraft:recipe_unlocked" -> rename(c, "recipe", "recipes");
                case "minecraft:recipe_crafted" -> rename(c, "recipe_id", "recipes");
                case "minecraft:enter_block" -> rename(c, "block", "blocks");
            }
            for (var field : c.entrySet()) {
                JsonElement value = field.getValue();
                if (value.isJsonArray() && !value.getAsJsonArray().isEmpty()) {
                    JsonElement first = value.getAsJsonArray().get(0);
                    if (first.isJsonObject() && first.getAsJsonObject().has("condition")) {
                        field.setValue(allOf(walk(value, GameplayData::lootNode).getAsJsonArray()));
                    }
                }
            }
            convertEntityField(c, "direct_source");
            if (c.has("killing_blow")) convertEntityField(c.getAsJsonObject("killing_blow"), "direct_entity");
        }
        return advancement;
    }

    private static void convertEntityField(JsonObject o, String name) {
        if (o.has(name)) o.add(name, entity(o.getAsJsonObject(name)));
    }

    private static JsonObject entity(JsonObject old) {
        var result = new JsonObject();
        for (var field : old.entrySet()) {
            var value = field.getValue();
            String key = field.getKey();
            switch (key) {
                case "type" -> result.add("minecraft:entity_type", value);
                case "vehicle", "passenger", "targeted_entity" -> result.add("minecraft:" + key, entity(value.getAsJsonObject()));
                case "type_specific" -> {
                    var predicate = value.getAsJsonObject();
                    String id = predicate.remove("type").getAsString();
                    if (id.equals("minecraft:player")) {
                        id = "minecraft:type_specific/player";
                        convertEntityField(predicate, "looking_at");
                    }
                    result.add(id, predicate);
                }
                default -> result.add(key.contains(":") ? key : "minecraft:" + key, value);
            }
        }
        return result;
    }

    static JsonElement loot(JsonObject loot) {
        loot.remove("random_sequence");
        return walk(loot, GameplayData::lootNode);
    }

    private static JsonElement lootNode(JsonObject o) {
        if (o.has("bonus_rolls") && o.get("bonus_rolls").isJsonPrimitive() && o.get("bonus_rolls").getAsDouble() == 0) {
            o.remove("bonus_rolls");
        }
        if (o.has("condition")) {
            rename(o, "condition", "type");
            switch (string(o, "type")) {
                case "minecraft:block_state_property" -> {
                    o.addProperty("type", "minecraft:match_block");
                    rename(o, "block", "blocks");
                    rename(o, "properties", "state");
                }
                case "minecraft:entity_properties" -> convertEntityField(o, "predicate");
                case "minecraft:match_tool" -> {
                    if (silkTouch(o.getAsJsonObject("predicate"))) return new JsonPrimitive("minecraft:tool/can_silk_touch");
                }
                case "neoforge:can_item_perform_ability" -> {
                    if (!string(o, "ability").equals("shears_dig")) throw new IllegalArgumentException("Неизвестное действие инструмента");
                    var predicate = new JsonObject();
                    predicate.addProperty("items", "#c:tools/shear");
                    var tag = typed("minecraft:match_tool");
                    tag.add("predicate", predicate);
                    var any = typed("minecraft:any_of");
                    any.add("terms", array(tag, new JsonPrimitive("minecraft:tool/can_shear")));
                    return any;
                }
            }
        }
        if (o.has("conditions")) o.add("condition", allOf(o.remove("conditions").getAsJsonArray()));
        if (o.has("function")) {
            rename(o, "function", "type");
            if (o.has("add") && !o.get("add").getAsBoolean()) o.remove("add");
        }
        if (o.has("functions")) {
            var modifiers = o.remove("functions").getAsJsonArray();
            o.add("modifier", modifiers.size() == 1 ? modifiers.get(0) : modifiers);
        }
        return o;
    }

    private static boolean silkTouch(JsonObject predicate) {
        if (predicate == null || predicate.size() != 1 || !predicate.has("predicates")) return false;
        var conditions = predicate.getAsJsonObject("predicates");
        if (conditions.size() != 1 || !conditions.has("minecraft:enchantments")) return false;
        var enchants = conditions.getAsJsonArray("minecraft:enchantments");
        if (enchants.size() != 1) return false;
        var rule = enchants.get(0).getAsJsonObject();
        var levels = rule.getAsJsonObject("levels");
        return string(rule, "enchantments").equals("minecraft:silk_touch") && levels != null
                && levels.size() == 1 && levels.has("min") && levels.get("min").getAsInt() == 1;
    }

    private static JsonElement allOf(JsonArray terms) {
        if (terms.size() == 1) return terms.get(0);
        var all = typed("minecraft:all_of");
        all.add("terms", terms);
        return all;
    }
}
