package rearth.oritech.port;

import com.google.gson.JsonParser;
import com.mojang.serialization.JsonOps;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.RegistryOps;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.material.Fluids;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import rearth.oritech.port.neo.common.crafting.SizedIngredient;
import rearth.oritech.port.neo.fluids.FluidStack;
import rearth.oritech.port.neo.fluids.crafting.SizedFluidIngredient;

import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Форматы JSON рецептов и аугментов Oritech: {"ingredient": ..., "amount"/"count": n}. */
class SizedIngredientCodecTest {
    private static RegistryOps<com.google.gson.JsonElement> ops;

    @BeforeAll
    static void bootstrap() {
        TestBootstrap.init();
        ops = RegistryOps.create(JsonOps.INSTANCE, HolderLookup.Provider.create(Stream.of(BuiltInRegistries.FLUID, BuiltInRegistries.ITEM)));
    }

    private static SizedFluidIngredient fluid(String json) {
        return SizedFluidIngredient.CODEC.parse(ops, JsonParser.parseString(json)).getOrThrow();
    }

    private static SizedIngredient item(String json) {
        return SizedIngredient.NESTED_CODEC.parse(ops, JsonParser.parseString(json)).getOrThrow();
    }

    @Test
    void fluidIngredientChecksFluidAndAmount() {
        var ingredient = fluid("{\"amount\": 250, \"ingredient\": \"minecraft:water\"}");
        assertEquals(250, ingredient.amount());
        assertTrue(ingredient.test(new FluidStack(Fluids.WATER, 250)));
        assertTrue(ingredient.test(new FluidStack(Fluids.WATER, 1000)));
        assertFalse(ingredient.test(new FluidStack(Fluids.WATER, 249)));
        assertFalse(ingredient.test(new FluidStack(Fluids.LAVA, 1000)));
        assertFalse(ingredient.test(FluidStack.EMPTY));
    }

    @Test
    void fluidIngredientDefaultsToOneBucket() {
        assertEquals(1000, fluid("{\"ingredient\": [\"minecraft:water\", \"minecraft:lava\"]}").amount());
    }

    @Test
    void itemIngredientChecksItemAndCount() {
        var ingredient = item("{\"count\": 16, \"ingredient\": \"minecraft:diamond\"}");
        assertEquals(16, ingredient.count());
        assertTrue(ingredient.test(new ItemStack(Items.DIAMOND, 16)));
        assertFalse(ingredient.test(new ItemStack(Items.DIAMOND, 15)));
        assertFalse(ingredient.test(new ItemStack(Items.EMERALD, 64)));
    }

    @Test
    void itemIngredientCountDefaultsToOne() {
        assertEquals(1, item("{\"ingredient\": \"minecraft:diamond\"}").count());
    }
}
