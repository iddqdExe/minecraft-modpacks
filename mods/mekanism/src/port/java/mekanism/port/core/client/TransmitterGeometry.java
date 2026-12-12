package mekanism.port.core.client;

import com.mojang.math.Transformation;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import mekanism.client.model.blockstate.TransmitterBlockStateModel;
import mekanism.common.Mekanism;
import mekanism.common.config.MekanismConfig;
import net.fabricmc.fabric.api.client.model.loading.v1.PreparableModelLoadingPlugin;
import net.minecraft.client.renderer.block.dispatch.ModelState;
import net.minecraft.client.resources.model.ModelBaker;
import net.minecraft.client.resources.model.ModelDebugName;
import net.minecraft.client.resources.model.cuboid.CuboidModel;
import net.minecraft.client.resources.model.geometry.BakedQuad;
import net.minecraft.client.resources.model.geometry.QuadCollection;
import net.minecraft.client.resources.model.geometry.UnbakedGeometry;
import net.minecraft.client.resources.model.sprite.TextureSlots;
import net.minecraft.core.Direction;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.ResourceManager;
import org.joml.Vector2f;
import org.joml.Vector3f;
import org.joml.Vector3fc;

/** Подмножество Wavefront для четырёх исходных сеток Mekanism. Все грани четырёхугольные. */
public final class TransmitterGeometry implements UnbakedGeometry {
    private final Map<String, List<Face>> groups = new HashMap<>();
    private final boolean contents;

    public static void register() {
        PreparableModelLoadingPlugin.register((state, executor) -> CompletableFuture.supplyAsync(() -> {
            try {
                var resources = state.resourceManager();
                var small = new TransmitterGeometry(resources, "block/transmitter_small.obj.mek", "block/transmitter_small.mtl", false);
                var large = new TransmitterGeometry(resources, "block/transmitter_large.obj.mek", "block/transmitter_large.mtl", false);
                var glass = new TransmitterGeometry(resources, "block/transmitter_large.obj.mek", "block/transmitter_glass_large.mtl", false);
                var contents = new TransmitterGeometry(resources, "transmitter_contents.obj", "transmitter_contents.mtl", true);
                return Map.of(Mekanism.rl("block/transmitter/small/small"), small, Mekanism.rl("block/transmitter/large/large"), large,
                      Mekanism.rl("block/transmitter/large/logistical_transporter/transporter"), large,
                      Mekanism.rl("block/transmitter/large/logistical_transporter/transporter_glass"), glass,
                      Mekanism.rl("transmitter_contents"), contents);
            } catch (IOException e) {
                throw new UncheckedIOException(e);
            }
        }, executor), (loaded, context) -> context.modifyModelOnLoad().register((model, info) -> {
            var geometry = loaded.get(info.id());
            if (geometry != null && model instanceof CuboidModel base) {
                return new CuboidModel(geometry, base.guiLight(), base.ambientOcclusion(), base.transforms(), base.textureSlots(), base.parent());
            }
            return model;
        }));
    }

    private static List<String[]> lines(ResourceManager resources, String path) throws IOException {
        try (var reader = resources.openAsReader(Mekanism.rl("models/" + path))) {
            return reader.lines().map(String::strip).filter(s -> !s.isEmpty() && !s.startsWith("#"))
                  .map(s -> s.split("\\s+")).toList();
        }
    }

    private TransmitterGeometry(ResourceManager resources, String obj, String mtl, boolean contents) throws IOException {
        this.contents = contents;
        var materials = new HashMap<String, Slot>();
        String name = "";
        int tint = -1;
        for (String[] row : lines(resources, mtl)) {
            switch (row[0]) {
                case "newmtl" -> {
                    name = row[1];
                    tint = -1;
                }
                case "neoforge_TintIndex" -> tint = Integer.parseInt(row[1]);
                case "map_Kd" -> materials.put(name, new Slot(row[1].substring(1), tint));
            }
        }
        var vertices = new ArrayList<Vector3f>();
        var uvs = new ArrayList<Vector2f>();
        var normals = new ArrayList<Direction>();
        List<Face> group = null;
        Slot slot = null;
        for (String[] row : lines(resources, obj)) {
            switch (row[0]) {
                case "o", "g" -> group = groups.computeIfAbsent(row[1], _ -> new ArrayList<>());
                case "usemtl" -> slot = materials.get(row[1]);
                case "v" -> vertices.add(vector(row));
                case "vn" -> {
                    var normal = vector(row);
                    normals.add(Direction.getApproximateNearest(normal.x, normal.y, normal.z));
                }
                case "vt" -> uvs.add(new Vector2f(Float.parseFloat(row[1]), 1 - Float.parseFloat(row[2])));
                case "f" -> {
                    if (row.length != 5 || slot == null || group == null) throw new IOException("Некорректная грань " + obj);
                    var positions = new Vector3fc[4];
                    var coords = new Vector2f[4];
                    Direction normal = null;
                    for (int i = 0; i < 4; i++) {
                        String[] indices = row[i + 1].split("/");
                        positions[i] = vertices.get(Integer.parseInt(indices[0]) - 1);
                        coords[i] = uvs.get(Integer.parseInt(indices[1]) - 1);
                        normal = normals.get(Integer.parseInt(indices[2]) - 1);
                    }
                    group.add(new Face(slot, positions, coords, normal));
                }
            }
        }
        if (!groups.keySet().containsAll(TransmitterBlockStateModel.ALL_PART_GROUPS)) throw new IOException("Не хватает групп " + obj);
    }

    private static Vector3f vector(String[] row) {
        return new Vector3f(Float.parseFloat(row[1]), Float.parseFloat(row[2]), Float.parseFloat(row[3]));
    }

    /** Без состояния блока предмет показывает шесть заглушек, как в исходных models/item. */
    @Override
    public QuadCollection bake(TextureSlots textures, ModelBaker baker, ModelState state, ModelDebugName name) {
        var builder = new QuadCollection.Builder();
        boolean opaque = !contents && MekanismConfig.client.opaqueTransmitters.get();
        for (var entry : groups.entrySet()) {
            if (state instanceof Parts parts ? !parts.groups.contains(entry.getKey()) : !entry.getKey().endsWith("NONE")) continue;
            boolean contiguous = state instanceof Parts parts && parts.contiguous;
            for (var face : entry.getValue()) {
                String id = face.slot.name;
                if (contiguous) id = id.contains("glass") ? "side_glass" : "side";
                if (opaque) id = (id.startsWith("center") ? "center" : "side") + (id.contains("glass") ? "_glass" : "") + "_opaque";
                var material = baker.materials().resolveSlot(textures, id, name);
                var sprite = material.sprite();
                var info = BakedQuad.MaterialInfo.of(material, sprite.transparency(), face.slot.tint, contents ? Direction.UP : null, 0);
                var pos = face.positions;
                if (!state.transformation().equals(Transformation.IDENTITY)) {
                    pos = new Vector3fc[4];
                    for (int i = 0; i < 4; i++) {
                        var vertex = new Vector3f(face.positions[i]).sub(0.5F, 0.5F, 0.5F);
                        pos[i] = state.transformation().getMatrix().transformPosition(vertex).add(0.5F, 0.5F, 0.5F);
                    }
                }
                long[] uv = new long[4];
                for (int i = 0; i < 4; i++) {
                    var point = face.uv[i];
                    uv[i] = net.minecraft.client.model.geom.builders.UVPair.pack(sprite.getU(point.x), sprite.getV(point.y));
                }
                builder.addUnculledFace(new BakedQuad(pos[0], pos[1], pos[2], pos[3], uv[0], uv[1], uv[2], uv[3], face.normal, info));
            }
        }
        return builder.build();
    }

    public record Parts(Set<String> groups, boolean contiguous, Transformation transformation) implements ModelState {}
    private record Slot(String name, int tint) {}
    private record Face(Slot slot, Vector3fc[] positions, Vector2f[] uv, Direction normal) {}
}
