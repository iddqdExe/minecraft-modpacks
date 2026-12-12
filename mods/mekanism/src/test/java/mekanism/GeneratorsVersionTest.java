package mekanism;

import com.google.gson.JsonParser;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.jar.JarFile;
import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.loader.api.Version;
import net.fabricmc.loader.api.metadata.version.VersionPredicate;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class GeneratorsVersionTest {
    @Test
    void requiresModuleBootstrap() throws Exception {
        try (var jar = new JarFile(System.getProperty("mekanism.generators.jar"));
             var reader = new InputStreamReader(jar.getInputStream(jar.getJarEntry("fabric.mod.json")), StandardCharsets.UTF_8)) {
            var mod = JsonParser.parseReader(reader).getAsJsonObject();
            var dependency = VersionPredicate.parse(mod.getAsJsonObject("depends").get("mekanism").getAsString());
            assertFalse(dependency.test(Version.parse("10.8.0-alpha+fabric.port.1")));
            assertTrue(dependency.test(FabricLoader.getInstance().getModContainer("mekanism").orElseThrow().getMetadata().getVersion()));
        }
    }
}
