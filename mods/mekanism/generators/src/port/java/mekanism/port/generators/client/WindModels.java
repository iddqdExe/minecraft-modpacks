package mekanism.port.generators.client;

import com.google.gson.JsonParser;
import java.io.IOException;
import java.io.StringReader;
import java.io.UncheckedIOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import mekanism.generators.client.model.GeneratorsModelCache;
import mekanism.generators.common.MekanismGenerators;
import net.fabricmc.fabric.api.client.model.loading.v1.PreparableModelLoadingPlugin;
import net.minecraft.client.model.geom.builders.UVPair;
import net.minecraft.client.resources.model.UnbakedModel;
import net.minecraft.client.resources.model.cuboid.CuboidModel;
import net.minecraft.client.resources.model.geometry.BakedQuad;
import net.minecraft.client.resources.model.geometry.QuadCollection;
import net.minecraft.client.resources.model.geometry.UnbakedGeometry;
import net.minecraft.core.Direction;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.ResourceManager;
import org.joml.Vector2f;
import org.joml.Vector3f;

/** Два OBJ из Blockbench в оригинале используют одну текстуру, четырёхугольники и flip_v. */
public final class WindModels {
    private WindModels() {}

    public static void register() {
        PreparableModelLoadingPlugin.<Map<Identifier, UnbakedModel>>register(
              (state, executor) -> CompletableFuture.supplyAsync(() -> load(state.resourceManager()), executor),
              (models, context) -> context.modifyModelOnLoad().register((original, data) -> models.getOrDefault(data.id(), original)));
        GeneratorsModelCache.init();
    }

    private static Map<Identifier, UnbakedModel> load(ResourceManager resources) {
        var models = new HashMap<Identifier, UnbakedModel>();
        for (String name : List.of("wind_generator", "wind_generator_blades")) {
            Identifier id = MekanismGenerators.rl("block/" + name);
            try (var reader = resources.openAsReader(id.withPath("models/" + id.getPath() + ".json"))) {
                var json = JsonParser.parseReader(reader).getAsJsonObject();
                boolean mast = name.equals("wind_generator");
                String loader = mast ? "neoforge:composite" : "neoforge:obj";
                if (!json.has("loader") || !loader.equals(json.get("loader").getAsString())) continue;
                var children = json.getAsJsonObject("children");
                if (mast && (children == null || !children.has("main") || !children.has("base"))) continue;
                var obj = mast ? children.getAsJsonObject("main") : json;
                if (!obj.has("model")) continue;
                var base = CuboidModel.fromStream(new StringReader((mast ? children.get("base") : json).toString()));
                var mesh = readMesh(resources, Identifier.parse(obj.get("model").getAsString()));
                UnbakedGeometry geometry = (slots, baker, state, debug) -> {
                    var quads = new QuadCollection.Builder();
                    if (mast) quads.addAll(base.geometry().bake(slots, baker, state, debug));
                    var material = baker.materials().resolveSlot(slots, "wind_generator", debug);
                    var sprite = material.sprite();
                    var info = BakedQuad.MaterialInfo.of(material, sprite.transparency(), -1, null, 0);
                    var rotation = state.transformation().getMatrix();
                    for (var face : mesh) {
                        var points = new Vector3f[4];
                        var uv = new long[4];
                        for (int i = 0; i < 4; i++) {
                            var v = face[i];
                            var point = new Vector3f(v.position);
                            if (mast) {
                                // Сдвиг main на [0.5, 0, 0.5] и поворот состояния вокруг центра блока.
                                rotation.transformPosition(point.add(0, -0.5F, 0)).add(0.5F, 0.5F, 0.5F);
                            }
                            points[i] = point;
                            uv[i] = UVPair.pack(sprite.getU(v.uv.x), sprite.getV(1 - v.uv.y));
                        }
                        var normal = new Vector3f(points[1]).sub(points[0]).cross(new Vector3f(points[2]).sub(points[0])).normalize();
                        quads.addUnculledFace(new BakedQuad(points[0], points[1], points[2], points[3], uv[0], uv[1], uv[2], uv[3],
                              Direction.getApproximateNearest(normal.x, normal.y, normal.z), info));
                    }
                    return quads.build();
                };
                models.put(id, new CuboidModel(geometry, base.guiLight(), base.ambientOcclusion(), base.transforms(), base.textureSlots(), base.parent()));
            } catch (IOException e) {
                throw new UncheckedIOException(id.toString(), e);
            }
        }
        return models;
    }

    private record Vertex(Vector3f position, Vector2f uv) {}

    private static List<Vertex[]> readMesh(ResourceManager resources, Identifier id) throws IOException {
        var positions = new ArrayList<Vector3f>();
        var uvs = new ArrayList<Vector2f>();
        var faces = new ArrayList<Vertex[]>();
        try (var input = resources.openAsReader(id)) {
            for (String line; (line = input.readLine()) != null;) {
                String[] row = line.strip().split("\\s+");
                switch (row[0]) {
                    case "v" -> positions.add(new Vector3f(Float.parseFloat(row[1]), Float.parseFloat(row[2]), Float.parseFloat(row[3])));
                    case "vt" -> uvs.add(new Vector2f(Float.parseFloat(row[1]), Float.parseFloat(row[2])));
                    case "f" -> {
                        if (row.length != 5) throw new IOException("Ожидался четырёхугольник " + id);
                        var face = new Vertex[4];
                        for (int i = 0; i < 4; i++) {
                            var indices = row[i + 1].split("/");
                            face[i] = new Vertex(positions.get(Integer.parseInt(indices[0]) - 1), uvs.get(Integer.parseInt(indices[1]) - 1));
                        }
                        faces.add(face);
                    }
                }
            }
        }
        return faces;
    }
}
