package mekanism.port;

import com.google.gson.JsonParser;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.Test;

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
