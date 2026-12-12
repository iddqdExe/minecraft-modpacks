package com.aetherteam.aetherii.port.assets;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.Map;

/** Адаптирует локальный ресурс-пак 26.1.2 до загрузки атласов. Исходные массивы только читаются. */
public final class ClientAssetConverter {
    static final String ROOT = "assets/aether_ii/";
    static final String TEXTURES = ROOT + "textures/";
    private static final String MODELS = ROOT + "models/";
    private static final String BLOCKS = MODELS + "block/";
    private static final String STATES = ROOT + "blockstates/";

    private ClientAssetConverter() {}

    public static Map<String, byte[]> convert(Map<String, byte[]> input) throws IOException {
        var result = new LinkedHashMap<>(input);
        for (var entry : input.entrySet()) {
            String path = entry.getKey();
            byte[] data = entry.getValue();
            if (!path.startsWith(ROOT)) continue;
            try {
                if (path.startsWith(TEXTURES) && path.contains("/color_palettes/")
                        && !path.startsWith(TEXTURES + "palettes/")) {
                    result.remove(path);
                    result.put(TEXTURES + "palettes/" + path.substring(TEXTURES.length()), data);
                } else if (path.startsWith(BLOCKS) && path.endsWith("_sign.json")) {
                    String sign = path.substring(BLOCKS.length(), path.length() - ".json".length());
                    SignConverter.convert(sign, read(data), result);
                    result.remove(path);
                } else if (path.startsWith(MODELS) && path.endsWith(".json")) {
                    JsonObject model = read(data);
                    if (convertModel(path, model)) result.put(path, encode(model));
                } else if (path.startsWith(STATES) && path.endsWith("_trunk.json")) {
                    JsonObject state = read(data);
                    for (JsonElement part : state.getAsJsonArray("multipart")) {
                        JsonObject apply = part.getAsJsonObject().getAsJsonObject("apply");
                        if (apply.has("type") && "aether_ii:trunk_corners".equals(apply.get("type").getAsString())) {
                            apply.add("fabric:type", apply.remove("type"));
                        }
                    }
                    result.put(path, encode(state));
                } else if (path.equals(ROOT + "sounds.json")) {
                    result.put(path, encode(convertSounds(read(data))));
                } else if (path.equals(TEXTURES + "block/amberoot_door_end.png")) {
                    result.put(path, SignConverter.padSquare(data));
                } else if (path.equals(ROOT + "shaders/core/cloud_cover.fsh")
                        || path.equals(ROOT + "shaders/core/entity_dither.fsh")) {
                    result.put(path, ShaderConverter.convert(data, path.endsWith("/entity_dither.fsh")));
                }
            } catch (IOException | RuntimeException e) {
                throw new IOException("Ошибка преобразования клиентского ресурса " + path, e);
            }
        }
        // У двух блоков в исходном архиве есть только текстуры предмета или сущности.
        alias(result, "entity/mural/mural_base", "block/mural");
        alias(result, "item/music_player_front", "block/music_block");
        return result;
    }

    private static void alias(Map<String, byte[]> files, String from, String to) {
        byte[] source = files.get(TEXTURES + from + ".png");
        if (source != null) files.putIfAbsent(TEXTURES + to + ".png", source);
    }

    private static JsonObject read(byte[] bytes) {
        return JsonParser.parseString(new String(bytes, StandardCharsets.UTF_8)).getAsJsonObject();
    }

    static byte[] encode(JsonObject json) {
        return json.toString().getBytes(StandardCharsets.UTF_8);
    }

    private static boolean convertModel(String path, JsonObject model) {
        boolean changed = false;
        if (model.has("loader") && "neoforge:composite".equals(model.get("loader").getAsString())) {
            model.remove("loader");
            model.addProperty("fabric:type", "aether_ii:composite");
            changed = true;
        }

        String parent = model.has("parent") ? model.get("parent").getAsString() : "";
        if ("minecraft:block/template_farmland".equals(parent)) {
            model.addProperty("parent", "minecraft:block/template_cube_bottom_top_indented");
            JsonObject textures = model.getAsJsonObject("textures");
            JsonElement soil = textures.remove("dirt");
            textures.add("bottom", soil);
            textures.add("side", soil);
            changed = true;
        } else if ("minecraft:item/template_bed".equals(parent)) {
            model.remove("parent");
            changed = true;
        } else if (path.equals(BLOCKS + "template_overlay.json") && !model.has("textures")) {
            model.add("textures", new JsonObject());
            model.getAsJsonObject("textures").addProperty("particle", "#side");
            changed = true;
        }

        if (model.has("textures")) {
            JsonObject faceData = new JsonObject();
            for (var texture : model.getAsJsonObject("textures").entrySet()) {
                if (!texture.getValue().isJsonObject()) continue;
                JsonObject layer = texture.getValue().getAsJsonObject();
                if (layer.has("neoforge_data")) {
                    faceData.add(texture.getKey(), layer.get("neoforge_data"));
                    texture.setValue(layer.get("sprite"));
                }
            }
            if (!faceData.isEmpty()) {
                model.addProperty("fabric:type", "aether_ii:face_data");
                model.add("face_data", faceData);
                changed = true;
            }
        }

        // Для полных граней куба и его тонких накладок задаём UV явно.
        // Подрезанные грани, например у слоёв снега, должны сохранить проекцию по размерам.
        if (path.startsWith(BLOCKS) && model.has("elements")
                && (parent.equals("minecraft:block/cube") || parent.equals("minecraft:block/block"))) {
            for (var element : model.getAsJsonArray("elements")) {
                JsonObject box = element.getAsJsonObject();
                for (var face : box.getAsJsonObject("faces").entrySet()) {
                    JsonObject side = face.getValue().getAsJsonObject();
                    if (!side.has("uv") && fullFace(box, face.getKey())) {
                        JsonArray uv = new JsonArray();
                        uv.add(0);
                        uv.add(0);
                        uv.add(16);
                        uv.add(16);
                        side.add("uv", uv);
                        changed = true;
                    }
                }
            }
        }
        return changed;
    }

    private static boolean fullFace(JsonObject box, String direction) {
        int normal = switch (direction) {
            case "east", "west" -> 0;
            case "up", "down" -> 1;
            case "north", "south" -> 2;
            default -> throw new IllegalArgumentException(direction);
        };
        for (int i = 0; i < 3; i++) {
            if (i == normal) continue;
            if (box.getAsJsonArray("from").get(i).getAsDouble() != 0
                    || box.getAsJsonArray("to").get(i).getAsDouble() != 16) return false;
        }
        return true;
    }

    private static JsonObject convertSounds(JsonObject sounds) {
        for (var event : sounds.entrySet()) {
            JsonArray entries = event.getValue().getAsJsonObject().getAsJsonArray("sounds");
            for (int i = 0; i < entries.size(); i++) {
                JsonElement sound = entries.get(i);
                boolean object = sound.isJsonObject();
                String name = (object ? sound.getAsJsonObject().get("name") : sound).getAsString();
                if (name.contains(":")) continue;
                if (object) sound.getAsJsonObject().addProperty("name", "minecraft:" + name);
                else entries.set(i, new com.google.gson.JsonPrimitive("minecraft:" + name));
            }
        }
        return sounds;
    }
}
