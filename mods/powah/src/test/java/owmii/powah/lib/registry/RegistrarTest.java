package owmii.powah.lib.registry;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.mojang.serialization.Lifecycle;
import java.util.List;
import net.minecraft.core.MappedRegistry;
import net.minecraft.core.Registry;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import org.junit.jupiter.api.Test;
import owmii.powah.test.TestBootstrap;

/**
 * Registrar — замена DeferredRegister NeoForge: записи объявляются в статических полях,
 * а в реестр попадают одним вызовом register() из ModInitializer, в порядке объявления.
 */
class RegistrarTest {
    static {
        TestBootstrap.init();
    }

    private static Registry<String> freshRegistry() {
        return new MappedRegistry<>(ResourceKey.createRegistryKey(Identifier.fromNamespaceAndPath("powah_test", "strings")), Lifecycle.stable());
    }

    @Test
    void entryKnowsIdAndKeyBeforeRegistration() {
        var registry = freshRegistry();
        var registrar = Registrar.create(registry, "powah");

        var entry = registrar.register("cell", () -> "value");

        assertEquals(Identifier.fromNamespaceAndPath("powah", "cell"), entry.getId());
        assertEquals(ResourceKey.create(registry.key(), entry.getId()), entry.key());
    }

    @Test
    void getBeforeRegistrationFails() {
        var registrar = Registrar.create(freshRegistry(), "powah");
        var entry = registrar.register("cell", () -> "value");

        assertThrows(IllegalStateException.class, entry::get);
    }

    @Test
    void registerPutsValuesIntoRegistryInOrder() {
        var registry = freshRegistry();
        var registrar = Registrar.create(registry, "powah");
        var first = registrar.register("first", () -> "a");
        var second = registrar.register("second", () -> "b");

        registrar.register();

        assertEquals("a", first.get());
        assertSame(registry.getValue(first.getId()), first.get());
        assertEquals(List.of("a", "b"), registry.stream().toList());
        assertEquals(List.of(first, second), List.copyOf(registrar.getEntries()));
    }

    @Test
    void factoryRunsOnceAtRegistration() {
        var calls = new int[1];
        var registrar = Registrar.create(freshRegistry(), "powah");
        var entry = registrar.register("cell", () -> {
            calls[0]++;
            return "value";
        });

        assertEquals(0, calls[0]);
        registrar.register();
        entry.get();
        entry.get();

        assertEquals(1, calls[0]);
    }

    @Test
    void addingAfterRegistrationFails() {
        var registrar = Registrar.create(freshRegistry(), "powah");
        registrar.register();

        assertThrows(IllegalStateException.class, () -> registrar.register("late", () -> "x"));
    }

    @Test
    void entriesAddedWhileIteratingAreRegisteredToo() {
        // Blcks добавляет BlockItem в Itms.DR, перебирая свои записи: порядок «сначала объявить, потом зарегистрировать»
        var registry = freshRegistry();
        var registrar = Registrar.create(registry, "powah");
        registrar.register("block", () -> "b");
        for (var entry : List.copyOf(registrar.getEntries())) {
            registrar.register(entry.getId().getPath() + "_item", () -> entry.get() + "_item");
        }

        registrar.register();

        assertEquals(List.of("b", "b_item"), registry.stream().toList());
    }
}
