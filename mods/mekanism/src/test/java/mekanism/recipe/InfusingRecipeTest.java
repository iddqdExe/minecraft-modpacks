package mekanism.recipe;

import com.google.gson.JsonParser;
import com.mojang.serialization.JsonOps;
import com.mojang.serialization.Lifecycle;
import io.netty.buffer.Unpooled;
import java.util.List;
import mekanism.TestBootstrap;
import mekanism.api.chemical.Chemical;
import mekanism.api.chemical.ChemicalResource;
import mekanism.api.chemical.ChemicalStack;
import net.minecraft.core.MappedRegistry;
import net.minecraft.core.Registry;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.RegistryOps;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class InfusingRecipeTest {
    private static ChemicalResource carbon;
    private static RegistryAccess access;

    @BeforeAll
    static void setup() {
        TestBootstrap.init();
        var chemicals = new MappedRegistry<>(Chemical.KEY, Lifecycle.stable());
        var id = Identifier.parse("example:charcoal");
        Registry.register(chemicals, id, new Chemical.Basic(id, -1, -1, 0));
        access = new RegistryAccess.ImmutableRegistryAccess(List.of(chemicals.freeze(), BuiltInRegistries.ITEM));
        carbon = ChemicalResource.of(access, id);
    }

    @Test
    void conversionAmountsRoundTripWithoutConsumingTheProbe() {
        var ops = RegistryOps.create(JsonOps.INSTANCE, access);
        var energy = EnergyConversion.CODEC.codec().parse(ops, JsonParser.parseString("""
                {"input":{"count":2,"ingredient":"minecraft:coal"},"output":12345}
                """)).getOrThrow();
        var chemical = ChemicalConversion.CODEC.codec().parse(ops, JsonParser.parseString("""
                {"input":{"count":2,"ingredient":"minecraft:coal"},
                 "output":{"id":"example:charcoal","amount":42},"group":"example:fuel"}
                """)).getOrThrow();
        var oneCoal = new ItemStack(Items.COAL);
        assertTrue(energy.matches(MekInput.probe(oneCoal, ChemicalResource.EMPTY), null));
        assertFalse(energy.matches(new MekInput(oneCoal, ChemicalStack.EMPTY), null));
        assertFalse(chemical.matches(new MekInput(oneCoal, ChemicalStack.EMPTY), null));
        var pair = new MekInput(oneCoal.copyWithCount(2), ChemicalStack.EMPTY);
        var buf = new RegistryFriendlyByteBuf(Unpooled.buffer(), access);
        try {
            EnergyConversion.STREAM_CODEC.encode(buf, energy);
            ChemicalConversion.STREAM_CODEC.encode(buf, chemical);
            var energyCopy = EnergyConversion.STREAM_CODEC.decode(buf);
            var chemicalCopy = ChemicalConversion.STREAM_CODEC.decode(buf);
            assertTrue(energyCopy.matches(pair, null));
            assertTrue(chemicalCopy.matches(pair, null));
            assertEquals(12345, energyCopy.output());
            assertEquals("example:fuel", chemicalCopy.group());
            assertEquals(carbon.toStack(42), chemicalCopy.output());
            assertFalse(buf.isReadable());
            assertEquals(1, oneCoal.getCount());
            assertEquals(2, pair.item().getCount());
        } finally {
            buf.release();
        }
    }

    @Test
    void datapackRecipeDistinguishesSlotProbeFromActualAmounts() {
        var ops = RegistryOps.create(JsonOps.INSTANCE, access);
        var recipe = InfusingRecipe.CODEC.codec().parse(ops, JsonParser.parseString("""
                {
                    "item_input": {"count": 3, "ingredient": "minecraft:iron_ingot"},
                    "chemical_input": {"amount": 20, "ingredient": "example:charcoal"},
                    "output": {"count": 2, "id": "minecraft:copper_ingot"},
                    "experience": 0.3,
                    "per_tick_usage": false
                }
                """)).getOrThrow();

        var iron = new ItemStack(Items.IRON_INGOT, 3);
        var full = new MekInput(iron, carbon.toStack(20));
        assertTrue(recipe.matches(full, null));
        assertTrue(recipe.matches(MekInput.probe(ItemStack.EMPTY, carbon), null));
        assertTrue(recipe.matches(MekInput.probe(iron.copyWithCount(1), ChemicalResource.EMPTY), null));
        assertFalse(recipe.matches(MekInput.probe(ItemStack.EMPTY, ChemicalResource.EMPTY), null));
        assertFalse(recipe.matches(MekInput.probe(new ItemStack(Items.GOLD_INGOT), carbon), null));
        assertFalse(recipe.matches(new MekInput(iron, ChemicalStack.EMPTY), null));
        assertFalse(recipe.matches(new MekInput(iron, carbon.toStack(19)), null));
        assertFalse(recipe.matches(new MekInput(iron.copyWithCount(2), carbon.toStack(20)), null));

        var buf = new RegistryFriendlyByteBuf(Unpooled.buffer(), access);
        try {
            InfusingRecipe.STREAM_CODEC.encode(buf, recipe);
            var copy = InfusingRecipe.STREAM_CODEC.decode(buf);
            assertTrue(copy.matches(full, null));
            assertEquals(3, copy.itemCount());
            assertEquals(20, copy.chemicalAmount());
            assertEquals(0.3F, copy.experience());
            assertFalse(copy.perTickUsage());
            assertEquals(2, copy.assemble(full).getCount());
            assertTrue(copy.assemble(full).is(Items.COPPER_INGOT));
            assertFalse(buf.isReadable());
        } finally {
            buf.release();
        }
    }
}
