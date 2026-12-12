package rearth.oritech.port;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonParser;
import com.mojang.serialization.JsonOps;
import net.minecraft.world.level.material.Fluids;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import rearth.oritech.port.neo.fluids.FluidStack;
import rearth.oritech.port.neo.fluids.FluidType;
import rearth.oritech.port.neo.transfer.fluid.FluidResource;

class FluidStackCodecTest {
    @BeforeAll
    static void bootstrap() {
        TestBootstrap.init();
    }

    @Test
    void parsesNeoForgeRecipeJson() {
        var json = JsonParser.parseString("{\"id\":\"minecraft:water\",\"amount\":250}");
        var stack = FluidStack.CODEC.parse(JsonOps.INSTANCE, json).getOrThrow();
        assertEquals(Fluids.WATER, stack.getFluid());
        assertEquals(250, stack.getAmount());
    }

    @Test
    void emptyStackRoundTripsThroughOptionalCodec() {
        var json = FluidStack.OPTIONAL_CODEC.encodeStart(JsonOps.INSTANCE, FluidStack.EMPTY).getOrThrow();
        assertTrue(FluidStack.OPTIONAL_CODEC.parse(JsonOps.INSTANCE, json).getOrThrow().isEmpty());
    }

    @Test
    void resourceIgnoresAmount() {
        assertEquals(FluidResource.of(new FluidStack(Fluids.WATER, 5)), FluidResource.of(Fluids.WATER));
        assertEquals(new FluidStack(Fluids.LAVA, 30).getAmount(), FluidResource.of(Fluids.LAVA).toStack(30).getAmount());
    }

    @Test
    void vanillaFluidsHaveTypes() {
        assertEquals(FluidType.WATER, FluidType.of(Fluids.FLOWING_WATER));
        assertEquals(1000, FluidType.BUCKET_VOLUME);
    }
}
