package com.aetherteam.aetherii.port.assets;

import com.google.gson.JsonObject;

import javax.imageio.ImageIO;
import javax.imageio.stream.MemoryCacheImageInputStream;
import javax.imageio.stream.MemoryCacheImageOutputStream;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.List;
import java.util.Map;

import static com.aetherteam.aetherii.port.assets.ClientAssetConverter.ROOT;
import static com.aetherteam.aetherii.port.assets.ClientAssetConverter.TEXTURES;
import static com.aetherteam.aetherii.port.assets.ClientAssetConverter.encode;

/** В 26.3 таблички используют блочные модели и квадратные спрайты вместо развёрток сущностей. */
final class SignConverter {
    private static final String BLOCK = "aether_ii:block/";
    private static final String MODEL = ROOT + "models/block/";
    private static final String STATE = ROOT + "blockstates/";

    private SignConverter() {}

    static void convert(String id, JsonObject legacy, Map<String, byte[]> files) throws IOException {
        boolean hanging = id.endsWith("_hanging_sign");
        String kind = hanging ? "hanging_sign" : "sign";
        String wood = id.substring(0, id.length() - kind.length() - 1);
        String entity = TEXTURES + "entity/signs/" + (hanging ? "hanging/" : "") + wood + ".png";
        String particle = legacy.getAsJsonObject("textures").get("particle").getAsString();
        files.put(TEXTURES + "block/" + id + ".png", sprite(files.get(entity), hanging));

        JsonObject standing = new JsonObject();
        for (boolean attached : hanging ? List.of(false, true) : List.of(false)) {
            String condition = hanging ? "attached=" + attached + "," : "";
            for (int step = 0; step < 16; step++) {
                String rotation = "_rot_" + (step % 4);
                String model = id + (attached ? "_attached" : "") + rotation;
                if (step < 4) {
                    String template = (attached ? "attached_" : "") + kind + rotation;
                    files.put(MODEL + model + ".json", model(template, id, particle));
                }
                standing.add(condition + "rotation=" + step, variant(model, step / 4));
            }
        }
        files.put(STATE + id + ".json", blockstate(standing));

        String wallId = wood + "_wall_" + kind;
        files.put(MODEL + wallId + ".json", model("wall_" + kind, id, particle));
        JsonObject wall = new JsonObject();
        List<String> directions = List.of("south", "west", "north", "east");
        for (int i = 0; i < directions.size(); i++) {
            wall.add("facing=" + directions.get(i), variant(wallId, i));
        }
        files.put(STATE + wallId + ".json", blockstate(wall));
    }

    private static byte[] model(String template, String texture, String particle) {
        JsonObject model = new JsonObject();
        model.addProperty("parent", "minecraft:block/template_" + template);
        JsonObject textures = new JsonObject();
        textures.addProperty("all", BLOCK + texture);
        textures.addProperty("particle", particle);
        model.add("textures", textures);
        return encode(model);
    }

    private static JsonObject variant(String model, int quarters) {
        JsonObject variant = new JsonObject();
        variant.addProperty("model", BLOCK + model);
        if (quarters != 0) variant.addProperty("y", quarters * 90);
        return variant;
    }

    private static byte[] blockstate(JsonObject variants) {
        JsonObject state = new JsonObject();
        state.add("variants", variants);
        return encode(state);
    }

    // Размеры граней по UV шаблонов 26.3. Отрицательные размеры разворачивают исходную грань.
    private static byte[] sprite(byte[] bytes, boolean hanging) throws IOException {
        BufferedImage source = read(bytes);
        if (source.getWidth() != 64 || source.getHeight() != 32) {
            throw new IOException("Ожидалась развёртка таблички 64×32");
        }
        BufferedImage out = new BufferedImage(32, 32, BufferedImage.TYPE_INT_ARGB);
        if (hanging) {
            // Перекладина настенной таблички.
            face(source, out, 4, 0, 16, 4, 0, 0);
            face(source, out, 4, 4, 20, 2, 0, 4);
            face(source, out, 24, 4, 16, 2, 0, 7);
            face(source, out, 0, 4, 4, 2, 16, 7);
            face(source, out, 20, 0, -16, -4, 0, 9);
            // Цепи при разных способах крепления.
            face(source, out, 14, 6, 12, 6, 20, 0);
            face(source, out, 0, 6, 3, 6, 22, 7);
            face(source, out, 6, 7, 3, 4, 28, 8);
            // Доска.
            face(source, out, 2, 12, 14, 2, 2, 14);
            face(source, out, 0, 14, 32, 10, 0, 16);
            face(source, out, 16, 12, 14, -2, 2, 26);
        } else {
            // Доска.
            face(source, out, 2, 0, 24, 2, 0, 0);
            face(source, out, 2, 2, 26, 12, 0, 2);
            face(source, out, 28, 2, 24, 12, 0, 16);
            face(source, out, 0, 2, 2, 12, 24, 16);
            face(source, out, 26, 0, 24, -2, 0, 28);
            // Стойка.
            face(source, out, 2, 16, 4, 14, 28, 0);
            face(source, out, 6, 16, 2, 14, 28, 16);
            face(source, out, 0, 16, 2, 14, 30, 16);
            face(source, out, 4, 0, 2, 2, 28, 30);
        }
        return png(out);
    }

    private static void face(BufferedImage source, BufferedImage target, int sx, int sy,
                             int width, int height, int dx, int dy) {
        for (int y = 0; y < Math.abs(height); y++) {
            for (int x = 0; x < Math.abs(width); x++) {
                int u = width > 0 ? x : -width - 1 - x;
                int v = height > 0 ? y : -height - 1 - y;
                target.setRGB(dx + x, dy + y, source.getRGB(sx + u, sy + v));
            }
        }
    }

    static byte[] padSquare(byte[] data) throws IOException {
        BufferedImage source = read(data);
        int size = source.getWidth();
        if (source.getHeight() == size) return data;
        if (source.getHeight() > size) throw new IOException("Некорректная высота торца двери");
        BufferedImage result = new BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB);
        face(source, result, 0, 0, size, source.getHeight(), 0, 0);
        return png(result);
    }

    private static BufferedImage read(byte[] data) throws IOException {
        if (data == null) throw new IOException("Не найдена текстура");
        // ImageIO может использовать файловый кэш по умолчанию. Все данные остаются в памяти.
        try (var stream = new MemoryCacheImageInputStream(new ByteArrayInputStream(data))) {
            var readers = ImageIO.getImageReadersByFormatName("png");
            if (!readers.hasNext()) throw new IOException("Недоступен декодер PNG");
            var reader = readers.next();
            try {
                reader.setInput(stream);
                return reader.read(0);
            } finally {
                reader.dispose();
            }
        }
    }

    private static byte[] png(BufferedImage image) throws IOException {
        var bytes = new ByteArrayOutputStream();
        try (var stream = new MemoryCacheImageOutputStream(bytes)) {
            if (!ImageIO.write(image, "png", stream)) throw new IOException("Недоступен кодировщик PNG");
        }
        return bytes.toByteArray();
    }
}
