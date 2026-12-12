package mekanism.recipe;

import com.google.gson.JsonParser;
import com.mojang.serialization.JsonOps;
import io.netty.buffer.Unpooled;
import java.util.List;
import mekanism.api.chemical.ChemicalResource;
import mekanism.api.chemical.ChemicalStack;
import mekanism.api.recipes.MekanismRecipeTypes;
import mekanism.api.recipes.basic.BasicChemicalConversionRecipe;
import mekanism.api.recipes.basic.BasicItemStackToEnergyRecipe;
import mekanism.api.recipes.basic.BasicMetallurgicInfuserRecipe;
import mekanism.api.recipes.book.ChemicalConversionBookCategory.ChemicalConversionBookInfo;
import mekanism.api.recipes.book.MetallurgicInfusingBookCategory.MetallurgicInfusingBookInfo;
import mekanism.api.recipes.vanilla_input.SingleItemChemicalRecipeInput;
import mekanism.common.recipe.lookup.cache.InputRecipeCache;
import mekanism.common.recipe.serializer.MekanismRecipeSerializer;
import net.minecraft.core.Registry;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.RegistryOps;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import static mekanism.TestChemicals.*;
import static org.junit.jupiter.api.Assertions.*;

class InfusingRecipeTest {
    private static ChemicalResource carbon;
    private static RegistryAccess access;

    @BeforeAll
    static void setup() {
        access = world(-1);
        carbon = resource(access, CHARCOAL);
        // Для конструкторов оригинала достаточна идентичность типа в реестре.
        for (var id : List.of(MekanismRecipeTypes.NAME_ENERGY_CONVERSION, MekanismRecipeTypes.NAME_CHEMICAL_CONVERSION,
                MekanismRecipeTypes.NAME_METALLURGIC_INFUSING)) {
            if (!BuiltInRegistries.RECIPE_TYPE.containsKey(id)) {
                Registry.register(BuiltInRegistries.RECIPE_TYPE, id, new RecipeType<>() {});
            }
        }
    }

    @Test
    void conversionAmountsRoundTripWithoutConsumingTheProbe() {
        var ops = RegistryOps.create(JsonOps.INSTANCE, access);
        var energySerializer = MekanismRecipeSerializer.itemToEnergy(BasicItemStackToEnergyRecipe::new);
        var chemicalSerializer = MekanismRecipeSerializer.itemToChemical(BasicChemicalConversionRecipe::new,
                ChemicalConversionBookInfo.MAP_CODEC, ChemicalConversionBookInfo.STREAM_CODEC);
        var energy = energySerializer.codec().codec().parse(ops, JsonParser.parseString("""
                {"input":{"count":2,"ingredient":"minecraft:coal"},"output":12345}
                """)).getOrThrow();
        var chemical = chemicalSerializer.codec().codec().parse(ops, JsonParser.parseString("""
                {"input":{"count":2,"ingredient":"minecraft:coal"},
                 "output":{"id":"example:charcoal","amount":42},"group":"example:fuel"}
                """)).getOrThrow();
        var oneCoal = new ItemStack(Items.COAL);
        assertTrue(energy.testType(oneCoal));
        assertFalse(energy.matches(new SingleRecipeInput(oneCoal), null));
        assertFalse(chemical.matches(new SingleRecipeInput(oneCoal), null));
        var pair = new SingleRecipeInput(oneCoal.copyWithCount(2));
        var buf = new RegistryFriendlyByteBuf(Unpooled.buffer(), access);
        try {
            energySerializer.streamCodec().encode(buf, energy);
            chemicalSerializer.streamCodec().encode(buf, chemical);
            var energyCopy = energySerializer.streamCodec().decode(buf);
            var chemicalCopy = chemicalSerializer.streamCodec().decode(buf);
            assertTrue(energyCopy.matches(pair, null));
            assertTrue(chemicalCopy.matches(pair, null));
            assertEquals(12345, energyCopy.getOutput(pair.item()));
            assertEquals("example:fuel", chemicalCopy.group());
            assertEquals(carbon.toStack(42), chemicalCopy.getOutput(pair.item()).create());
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
        var serializer = MekanismRecipeSerializer.itemChemicalToItem(BasicMetallurgicInfuserRecipe::new,
                MetallurgicInfusingBookInfo.MAP_CODEC, MetallurgicInfusingBookInfo.STREAM_CODEC);
        var recipe = serializer.codec().codec().parse(ops, JsonParser.parseString("""
                {
                    "item_input": {"count": 3, "ingredient": "minecraft:iron_ingot"},
                    "chemical_input": {"amount": 20, "ingredient": "example:charcoal"},
                    "output": {"count": 2, "id": "minecraft:copper_ingot"},
                    "experience": 0.3,
                    "per_tick_usage": false
                }
                """)).getOrThrow();

        var iron = new ItemStack(Items.IRON_INGOT, 3);
        var full = new SingleItemChemicalRecipeInput(iron, carbon.toStack(20));
        // Проверка слота в оригинале идёт через индекс рецептов, без расхода и сравнения количеств.
        var cache = new InputRecipeCache.ItemChemical<BasicMetallurgicInfuserRecipe>(null,
                BasicMetallurgicInfuserRecipe::getItemInput, BasicMetallurgicInfuserRecipe::getChemicalInput) {
            {
                var id = ResourceKey.create(Registries.RECIPE, Identifier.parse("example:infusing"));
                initCache(List.of(new RecipeHolder<>(id, recipe)));
                initialized = true;
            }
        };
        assertTrue(recipe.matches(full, null));
        assertTrue(cache.containsInputAB(null, ItemStack.EMPTY, carbon));
        assertTrue(cache.containsInputBA(null, iron.copyWithCount(1), ChemicalResource.EMPTY));
        assertFalse(cache.containsInputAB(null, ItemStack.EMPTY, ChemicalResource.EMPTY));
        assertFalse(cache.containsInputAB(null, new ItemStack(Items.GOLD_INGOT), carbon));
        assertFalse(recipe.matches(new SingleItemChemicalRecipeInput(iron, ChemicalStack.EMPTY), null));
        assertFalse(recipe.matches(new SingleItemChemicalRecipeInput(iron, carbon.toStack(19)), null));
        assertFalse(recipe.matches(new SingleItemChemicalRecipeInput(iron.copyWithCount(2), carbon.toStack(20)), null));

        var buf = new RegistryFriendlyByteBuf(Unpooled.buffer(), access);
        try {
            serializer.streamCodec().encode(buf, recipe);
            var copy = serializer.streamCodec().decode(buf);
            assertTrue(copy.matches(full, null));
            assertEquals(3, copy.getItemInput().ingredient().count());
            assertEquals(20, copy.getChemicalInput().amount());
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
