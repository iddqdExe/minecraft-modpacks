package com.aetherteam.aetherii.port.assets;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.regex.MatchResult;
import java.util.regex.Pattern;

/** Переносит интерфейс фрагментных шейдеров на core/entity.vsh и core/position_color.vsh 26.3. */
final class ShaderConverter {
    private static final Map<String, Integer> ENTITY_INPUTS = Map.of(
            "sphericalVertexDistance", 0, "cylindricalVertexDistance", 1,
            "vertexColor", 2, "vertexPerFaceColorBack", 2, "vertexPerFaceColorFront", 3,
            "lightMapColor", 4, "overlayColor", 5, "texCoord0", 6);
    private static final Pattern INPUT = Pattern.compile("(?m)^\\h*(in\\h+\\w+\\h+(\\w+);)");
    private static final Pattern OUTPUT = Pattern.compile("(?m)^\\h*fragColor\\h*=\\h*([^;]+);");

    private ShaderConverter() {}

    static byte[] convert(byte[] bytes, boolean entity) throws IOException {
        String source = new String(bytes, StandardCharsets.UTF_8).replace("\r\n", "\n");
        if (!source.startsWith("#version 150\n")) throw new IOException("Ожидался GLSL 150");
        source = source.replace("#version 150", "#version 330\n#extension GL_ARB_separate_shader_objects : require")
                .replace("#moj_import", "#include");
        var locations = entity ? ENTITY_INPUTS : Map.of("vertexColor", 0);
        source = INPUT.matcher(source).replaceAll(input -> locate(input, locations));
        int declaration = source.indexOf("out vec4 fragColor;");
        if (declaration < 0) throw new IOException("Отсутствует выход шейдера");
        source = source.replace("out vec4 fragColor;", """
                #include <minecraft:oit.glsl>
                #ifndef OIT_ALPHA_ONLY
                layout(location = 0) out vec4 fragColor;
                #endif""");

        // При проходе по альфа-каналу vertex shader не заполняет overlay и lightmap.
        int main = source.indexOf("void main()");
        var write = OUTPUT.matcher(source);
        if (main < 0 || !write.find(main)) throw new IOException("Не найден вывод цвета");
        int split = entity ? source.indexOf("#ifndef NO_OVERLAY", main) : write.start();
        if (split < main || split > write.start()) throw new IOException("Не найдена граница расчёта освещения");
        String expression = write.group(1);
        StringBuilder shader = new StringBuilder(source.substring(0, split));
        if (!entity) shader.append("color = ").append(expression).append(";\n");
        shader.append("""
                #ifdef OIT_ALPHA_ONLY
                    executeAlphaOnlyPhase(gl_FragCoord.z, color.a);
                #else
                """);
        if (entity) {
            shader.append(source, split, write.start());
            shader.append("    vec4 aetherFog = FogColor;\n");
        }
        shader.append("#ifdef OIT_ACCUMULATE\n    color = sampleColorForAccumulation(color);\n");
        if (entity) shader.append("    aetherFog.rgb *= color.a;\n");
        shader.append("#endif\n    fragColor = ")
                .append(entity ? expression.replace("FogColor", "aetherFog") : "color")
                .append(";\n#endif\n").append(source, write.end(), source.length());
        return shader.toString().getBytes(StandardCharsets.UTF_8);
    }

    private static String locate(MatchResult input, Map<String, Integer> locations) {
        Integer slot = locations.get(input.group(2));
        if (slot == null) throw new IllegalArgumentException("Неизвестный вход шейдера " + input.group(2));
        return "layout(location = " + slot + ") " + input.group(1);
    }
}
