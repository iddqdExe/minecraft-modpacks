package com.aetherteam.aetherii.port.pack;

import com.aetherteam.aetherii.port.assets.ClientAssetConverter;
import com.aetherteam.aetherii.port.data.ServerDataConverter;
import com.mojang.logging.LogUtils;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.AbstractPackMetadataResources;
import net.minecraft.server.packs.PackLocationInfo;
import net.minecraft.server.packs.PackMetadataResources;
import net.minecraft.server.packs.PackResources;
import net.minecraft.server.packs.PackSelectionConfig;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.repository.Pack;
import net.minecraft.server.packs.repository.PackSource;
import net.minecraft.server.packs.resources.IoSupplier;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.EnumMap;
import java.util.Map;
import java.util.NavigableMap;
import java.util.Optional;
import java.util.Set;
import java.util.TreeMap;
import java.util.stream.Stream;

/** Виртуальный пакет для локального оригинала. Не извлекаем файлы в папку игры или мира. */
public final class LocalPack extends AbstractPackMetadataResources implements PackResources {
    private static final Map<PackType, Index> CACHE = new EnumMap<>(PackType.class);
    private final PackType type;
    private final Index index;

    private LocalPack(PackLocationInfo location, PackType type, Index index) {
        super(location);
        this.type = type;
        this.index = index;
    }

    static LocalPack fromFiles(PackLocationInfo location, PackType type, Map<String, byte[]> files) {
        return new LocalPack(location, type, new Index(type, files));
    }

    public static Pack create(PackType type) {
        var location = new PackLocationInfo("aether_ii/" + type.getDirectory(),
                Component.literal("The Aether II · alpha.4.2"), PackSource.BUILT_IN, Optional.empty());
        var supplier = new Pack.ResourcesSupplier() {
            @Override
            public PackMetadataResources openMetadata(PackLocationInfo info) {
                return new LocalPack(info, type, Index.EMPTY);
            }

            @Override
            public Stream<PackResources> openResources(PackLocationInfo info, Pack.Metadata metadata) {
                return Stream.of(new LocalPack(info, type, load(type)));
            }
        };
        Pack pack = Pack.readMetaAndCreate(location, supplier, type,
                type == PackType.CLIENT_RESOURCES
                        ? new PackSelectionConfig(true, Pack.Position.TOP, false)
                        : new PackSelectionConfig(true, Pack.Position.BOTTOM, true));
        if (pack == null) throw new IllegalStateException("Не прочитаны метаданные " + location.id());
        return pack;
    }

    private static synchronized Index load(PackType type) {
        // Только один разрешённый SHA-512. При F3+T и /reload переиспользуем неизменяемые байты.
        return CACHE.computeIfAbsent(type, key -> {
            Path source = OriginalArchive.locate(FabricLoader.getInstance().getGameDir());
            try {
                Map<String, byte[]> converted = key == PackType.SERVER_DATA
                        ? ServerDataConverter.convert(OriginalArchive.readData(source))
                        : ClientAssetConverter.convert(OriginalArchive.readAssets(source));
                var result = new Index(key, converted);
                LogUtils.getLogger().info("Aether II · локальный пакет {} — {} файлов", key, converted.size());
                return result;
            } catch (IOException e) {
                throw new UncheckedIOException("Не удалось открыть оригинал The Aether II из " + source
                        + ". " + e.getMessage(), e);
            }
        });
    }

    @Override
    public IoSupplier<InputStream> getRootResource(String... elements) {
        if (elements.length != 1 || !"pack.mcmeta".equals(elements[0])) return null;
        String version = type == PackType.SERVER_DATA ? "[121,0]" : "[97,1]";
        String meta = """
                {"pack":{"description":"The Aether II","min_format":%s,"max_format":%s}}
                """.formatted(version, version);
        return () -> new ByteArrayInputStream(meta.getBytes(StandardCharsets.UTF_8));
    }

    @Override
    public Set<String> getNamespaces(PackType requested) {
        return requested == type ? index.namespaces.keySet() : Set.of();
    }

    @Override
    public IoSupplier<InputStream> getResource(PackType requested, Identifier id) {
        if (requested != type) return null;
        var entries = index.namespaces.get(id.getNamespace());
        byte[] bytes = entries == null ? null : entries.get(id.getPath());
        return bytes == null ? null : () -> new ByteArrayInputStream(bytes);
    }

    @Override
    public void listResources(PackType requested, String namespace, String directory, ResourceOutput output) {
        if (requested != type) return;
        var entries = index.namespaces.get(namespace);
        if (entries == null) return;
        String prefix = directory.isEmpty() || directory.endsWith("/") ? directory : directory + "/";
        for (var entry : entries.tailMap(prefix).entrySet()) {
            if (!entry.getKey().startsWith(prefix)) break;
            byte[] bytes = entry.getValue();
            output.accept(Identifier.fromNamespaceAndPath(namespace, entry.getKey()), () -> new ByteArrayInputStream(bytes));
        }
    }

    @Override
    public void close() {
        // Файловые потоки закрыты в OriginalArchive до публикации индекса.
    }

    private static final class Index {
        static final Index EMPTY = new Index(PackType.SERVER_DATA, Map.of());
        final Map<String, NavigableMap<String, byte[]>> namespaces;

        Index(PackType type, Map<String, byte[]> files) {
            var map = new TreeMap<String, NavigableMap<String, byte[]>>();
            files.forEach((path, bytes) -> {
                String[] parts = path.split("/", 3);
                if (parts.length != 3 || !parts[0].equals(type.getDirectory())
                        || Identifier.tryBuild(parts[1], parts[2]) == null) {
                    throw new IllegalArgumentException("Неверный путь ресурса Aether II: " + path);
                }
                map.computeIfAbsent(parts[1], ignored -> new TreeMap<>()).put(parts[2], bytes);
            });
            namespaces = Map.copyOf(map);
        }
    }
}
