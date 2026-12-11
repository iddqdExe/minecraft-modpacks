package owmii.powah.lib.datamap;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import com.google.gson.JsonParser;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import org.junit.jupiter.api.Test;
import owmii.powah.test.TestBootstrap;

class DataMapTypeTest {
    static {
        TestBootstrap.init();
    }

    record Fuel(int energy) {
        static final Codec<Fuel> CODEC = RecordCodecBuilder.create(b -> b.group(
                Codec.INT.fieldOf("energy").forGetter(Fuel::energy)).apply(b, Fuel::new));
    }

    private static DataMapType<Fluid, Fuel> type() {
        return DataMapType.builder(Identifier.parse("powah:magmator_fuel"), Registries.FLUID, Fuel.CODEC).synced(Fuel.CODEC, true).build();
    }

    @Test
    void fileLocationFollowsNeoForgeLayout() {
        assertEquals(Identifier.parse("powah:data_maps/fluid/magmator_fuel.json"), type().fileLocation());
    }

    @Test
    void valuesComeFromLoadedFiles() {
        var type = type();
        type.beginReload();
        type.applyFile(JsonParser.parseString("{\"values\": {\"minecraft:lava\": {\"energy\": 10000}}}").getAsJsonObject());

        assertEquals(new Fuel(10000), type.get(Fluids.LAVA));
        assertNull(type.get(Fluids.WATER));
    }

    @Test
    void reloadForgetsOldValues() {
        var type = type();
        type.beginReload();
        type.applyFile(JsonParser.parseString("{\"values\": {\"minecraft:lava\": {\"energy\": 10000}}}").getAsJsonObject());
        type.get(Fluids.LAVA);

        type.beginReload();

        assertNull(type.get(Fluids.LAVA));
    }

    @Test
    void syncedValuesReachClientCopy() {
        var server = type();
        server.beginReload();
        server.applyFile(JsonParser.parseString("{\"values\": {\"minecraft:lava\": {\"energy\": 42}}}").getAsJsonObject());
        var client = type();

        client.applySynced(server.encodeForSync());

        assertEquals(new Fuel(42), client.get(Fluids.LAVA));
    }
}
