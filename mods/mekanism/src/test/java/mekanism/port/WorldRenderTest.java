package mekanism.port;

import com.google.gson.JsonParser;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.TreeSet;
import java.util.regex.Pattern;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FieldInsnNode;
import org.objectweb.asm.tree.MethodInsnNode;

import static org.junit.jupiter.api.Assertions.*;

/** Проверяем обработанные ресурсы без запуска клиента и загрузки классов рендера в серверную JVM. */
class WorldRenderTest {
    @Test
    void allTransmitterVariantsUseFabricModels() throws Exception {
        try (var files = Files.list(Path.of("build/resources/main/assets/mekanism/blockstates"))) {
            var transmitters = files.filter(path -> path.getFileName().toString().matches(
                  ".+_(universal_cable|mechanical_pipe|pressurized_tube|thermodynamic_conductor|transporter)\\.json")).toList();
            assertEquals(22, transmitters.size());
            for (var file : transmitters) {
                var variant = JsonParser.parseString(Files.readString(file)).getAsJsonObject()
                      .getAsJsonObject("variants").getAsJsonObject("");
                assertTrue(variant.has("fabric:type"), file.toString());
                assertEquals("mekanism:special/transmitter", variant.get("fabric:type").getAsString(), file.toString());
            }
        }
    }

    @Test
    void everyOriginalBlockEntityRendererHasAFabricRegistration() throws Exception {
        var original = Files.readString(Path.of("original/src/main/java/mekanism/client/ClientRegistration.java"));
        var expected = new TreeSet<String>();
        Pattern.compile("MekanismTileEntityTypes[.]([A-Z_]+)").matcher(original).results().forEach(match -> expected.add(match.group(1)));
        assertEquals(52, expected.size());

        var registered = new TreeSet<String>();
        int calls = 0;
        var client = Path.of(System.getProperty("mekanism.test.classes"), "mekanism/port/core/client");
        for (String file : List.of("MachineModels.class", "WorldRenderers.class")) {
            var node = new ClassNode();
            new ClassReader(Files.readAllBytes(client.resolve(file))).accept(node, ClassReader.SKIP_DEBUG);
            for (var method : node.methods) {
                for (var insn : method.instructions) {
                    if (insn instanceof FieldInsnNode field && field.owner.equals("mekanism/common/registries/MekanismTileEntityTypes")) {
                        registered.add(field.name);
                    }
                    if (insn instanceof MethodInsnNode call && call.owner.equals("net/fabricmc/fabric/api/client/rendering/v1/BlockEntityRendererRegistry")
                          && call.name.equals("register")) calls++;
                }
            }
        }
        assertEquals(expected, registered);
        assertEquals(expected.size(), calls);
    }

    @Test
    void worldRenderersPackaged() {
        var client = Path.of(System.getProperty("mekanism.test.classes"), "mekanism/client");
        for (String id : List.of("UniversalCable", "MechanicalPipe", "PressurizedTube", "ThermodynamicConductor", "LogisticalTransporter")) {
            assertTrue(Files.isRegularFile(client.resolve("render/transmitter/Render" + id + ".class")), id);
        }
        for (String id : List.of("DynamicTank", "ThermalEvaporationPlant", "ThermoelectricBoiler", "SPS", "Bin", "PersonalChest",
              "IndustrialAlarm", "DigitalMiner", "DimensionalStabilizer", "NutritionalLiquifier", "PigmentMixer", "SeismicVibrator", "Teleporter")) {
            assertTrue(Files.isRegularFile(client.resolve("render/tileentity/Render" + id + ".class")), id);
        }
        for (String id : List.of("JetpackFlame", "JetpackSmoke", "Laser", "Radiation", "ScubaBubble")) {
            assertTrue(Files.isRegularFile(client.resolve("particle/" + id + "Particle.class")), id);
        }
        assertTrue(Files.isRegularFile(client.resolve("render/entity/RenderRobit.class")));
        assertTrue(Files.isRegularFile(client.resolve("render/entity/RenderFlame.class")));
    }
}
