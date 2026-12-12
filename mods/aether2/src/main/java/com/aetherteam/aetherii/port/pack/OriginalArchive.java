package com.aetherteam.aetherii.port.pack;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

/** Оригинал читается как архив ресурсов. Ни один класс из него не загружается. */
public final class OriginalArchive {
    public static final String VERSION_URL = "https://modrinth.com/mod/aether-ii/version/hVPk1MVE";
    public static final String FILE_NAME = "aether_ii-26.1.2-alpha.4.2-neoforge.jar";
    private static final String NITROGEN = "META-INF/jarjar/nitrogen_internals-26.1.2-1.3.5-neoforge.jar";
    private static final long FILE_SIZE = 81_041_337L;
    private static final byte[] HASH = HexFormat.of().parseHex(
            "788029b80aa87aa61c97d46ef188d7a630f7f910860e24ca11ac29989b8b3b031587d94ebce040414e6f87cd9fb0a9823e562b69ee1ac4559f7cdbc99973dc53");

    private OriginalArchive() {}

    public static Path locate(Path gameDir) {
        String override = System.getProperty("aether.original", "");
        return override.isBlank() ? gameDir.resolve("aether-source").resolve(FILE_NAME)
                : gameDir.resolve(override).normalize();
    }

    private static IOException invalid(Path file, String reason) {
        return new IOException("The Aether II: " + reason + ". Нужен неизменённый файл " + FILE_NAME
                + " с " + VERSION_URL + " по пути " + file + " (вне mods).");
    }

    private static byte[] verified(Path file) throws IOException {
        if (!Files.isRegularFile(file)) throw invalid(file, "нет оригинала");
        if (Files.size(file) != FILE_SIZE) throw invalid(file, "неверный размер архива");
        // Проверяем именно те байты, которые будем читать, даже при замене файла во время запуска.
        byte[] bytes = Files.readAllBytes(file);
        try {
            if (!MessageDigest.isEqual(HASH, MessageDigest.getInstance("SHA-512").digest(bytes))) {
                throw invalid(file, "не совпадает SHA-512 релиза alpha.4.2");
            }
        } catch (NoSuchAlgorithmException e) {
            throw new AssertionError(e);
        }
        return bytes;
    }

    public static Map<String, byte[]> readData(Path file) throws IOException {
        return read(new ByteArrayInputStream(verified(file)), false);
    }

    public static Map<String, byte[]> readAssets(Path file) throws IOException {
        return read(new ByteArrayInputStream(verified(file)), true);
    }

    // Вне проверки хэша вызывается только из тестов с искусственными ZIP.
    static Map<String, byte[]> read(InputStream input, boolean client) throws IOException {
        var files = new LinkedHashMap<String, byte[]>();
        byte[] library = collect(input, client ? "assets/" : "data/", files);
        if (library == null) throw new IOException("В оригинале отсутствует " + NITROGEN);
        if (client) collect(new ByteArrayInputStream(library), "assets/nitrogen_internals/", files);
        return files;
    }

    private static byte[] collect(InputStream input, String prefix, Map<String, byte[]> files) throws IOException {
        byte[] library = null;
        try (ZipInputStream zip = new ZipInputStream(input)) {
            for (ZipEntry entry; (entry = zip.getNextEntry()) != null;) {
                if (entry.isDirectory()) continue;
                String name = entry.getName();
                if (NITROGEN.equals(name)) {
                    library = prefix.equals("assets/") ? zip.readAllBytes() : new byte[0];
                } else if (name.startsWith(prefix) && !name.endsWith(".class") && !name.endsWith(".jar")) {
                    if (name.contains("..") || name.contains("\\") || files.putIfAbsent(name, zip.readAllBytes()) != null) {
                        throw new IOException("Недопустимый путь или повтор в пакете Aether II: " + name);
                    }
                }
            }
        }
        return library;
    }
}
