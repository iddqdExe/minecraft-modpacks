package mekanism;

import com.google.gson.JsonParser;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.jar.JarFile;
import mekanism.api.IMekanismAccess;
import net.fabricmc.loader.api.FabricLoader;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class JeiIsolationTest {
    @Test
    void optionalPluginInCoreJar() throws Exception {
        try (var jar = new JarFile(System.getProperty("mekanism.jei.jar"));
             var reader = new InputStreamReader(jar.getInputStream(jar.getJarEntry("fabric.mod.json")), StandardCharsets.UTF_8)) {
            var metadata = JsonParser.parseReader(reader).getAsJsonObject();
            assertFalse(metadata.getAsJsonObject("depends").has("jei"));
            var plugins = metadata.getAsJsonObject("entrypoints").getAsJsonArray("jei_mod_plugin");
            assertNotNull(plugins, "Нет точки входа JEI в Fabric");
            assertEquals(1, plugins.size());
            var plugin = plugins.get(0).getAsString();
            assertEquals("mekanism.client.recipe_viewer.jei.MekanismJEI", plugin);
            assertNotNull(jar.getEntry(plugin.replace('.', '/') + ".class"));
            for (var entry : jar.stream().filter(e -> !e.isDirectory()).toList()) {
                var path = entry.getName();
                assertFalse(path.startsWith("mezz/") || path.endsWith(".jar") && path.contains("jei"), path);
                if (path.endsWith(".class") && !path.startsWith("mekanism/client/recipe_viewer/jei/")
                        && !path.equals("mekanism/api/integration/jei/IMekanismJEIHelper.class")) {
                    var bytes = jar.getInputStream(entry).readAllBytes();
                    assertFalse(new String(bytes, StandardCharsets.ISO_8859_1).contains("mezz/jei/"), path);
                }
            }
        }
    }

    @Test
    void coreDoesNotLoadJei() {
        assertFalse(FabricLoader.getInstance().isModLoaded("jei"));
        assertThrows(ClassNotFoundException.class, () -> Class.forName("mezz.jei.api.IModPlugin"));
        assertThrows(IllegalStateException.class, () -> IMekanismAccess.INSTANCE.jeiHelper());
    }
}
