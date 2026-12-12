package mekanism.port.recipe;

import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import com.mojang.serialization.Codec;
import com.mojang.serialization.JsonOps;
import com.mojang.serialization.Lifecycle;
import io.netty.buffer.Unpooled;
import java.util.List;
import java.util.Map;
import mekanism.TestBootstrap;
import mekanism.api.recipes.ingredients.ItemStackIngredient;
import mekanism.port.neo.common.util.NeoForgeExtraCodecs;
import mekanism.port.neo.registries.holdersets.AnyHolderSet;
import mekanism.port.neo.registries.holdersets.OrHolderSet;
import net.minecraft.core.HolderSet;
import net.minecraft.core.MappedRegistry;
import net.minecraft.core.Registry;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.RegistryOps;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class IngredientPortTest {
    private static RegistryAccess access;
    private static RegistryOps<JsonElement> ops;

    @BeforeAll
    static void bootstrap() {
        TestBootstrap.init();
        access = new RegistryAccess.ImmutableRegistryAccess(List.of(BuiltInRegistries.ITEM));
        ops = RegistryOps.create(JsonOps.INSTANCE, access);
    }

    @Test
    void itemCountDefaultsToOneAndRejectsNonPositiveAmounts() {
        var input = JsonParser.parseString("""
                {"ingredient":"minecraft:copper_ingot"}
                """).getAsJsonObject();
        var ingredient = ItemStackIngredient.CODEC.parse(ops, input).getOrThrow();
        assertTrue(ingredient.test(new ItemStack(Items.COPPER_INGOT)));
        assertFalse(ingredient.test(new ItemStack(Items.IRON_INGOT)));
        assertEquals(1, ingredient.getMatchingInstance(new ItemStack(Items.COPPER_INGOT, 4)).getCount());
        assertEquals(input, ItemStackIngredient.CODEC.encodeStart(ops, ingredient).getOrThrow());
        for (int count : List.of(0, -1)) {
            input.addProperty("count", count);
            assertTrue(ItemStackIngredient.CODEC.parse(ops, input).isError());
        }
    }

    @Test
    void itemCountSurvivesStreamRoundTrip() {
        var ingredient = ItemStackIngredient.CODEC.parse(ops, JsonParser.parseString("""
                {"ingredient":"minecraft:copper_ingot","count":3}
                """)).getOrThrow();
        var buffer = new RegistryFriendlyByteBuf(Unpooled.buffer(), access);
        try {
            ItemStackIngredient.STREAM_CODEC.encode(buffer, ingredient);
            var copy = ItemStackIngredient.STREAM_CODEC.decode(buffer);
            assertEquals(0, buffer.readableBytes());
            assertFalse(copy.test(new ItemStack(Items.COPPER_INGOT, 2)));
            assertTrue(copy.test(new ItemStack(Items.COPPER_INGOT, 3)));
            assertEquals(3, copy.getMatchingInstance(new ItemStack(Items.COPPER_INGOT, 4)).getCount());
        } finally {
            buffer.release();
        }
    }

    @Test
    void legacyIngredientListAliasDoesNotHideMalformedChildren() {
        var codec = NeoForgeExtraCodecs.aliasedFieldOf(
                Codec.STRING.listOf(1, Integer.MAX_VALUE), "children", "ingredients").codec();
        var legacy = JsonParser.parseString("""
                {"ingredients":["mekanism:carbon"]}
                """).getAsJsonObject();
        var decoded = codec.parse(JsonOps.INSTANCE, legacy).getOrThrow();
        assertEquals(List.of("mekanism:carbon"), decoded);
        assertEquals(JsonParser.parseString("""
                {"children":["mekanism:carbon"]}
                """), codec.encodeStart(JsonOps.INSTANCE, decoded).getOrThrow());
        legacy.add("children", JsonParser.parseString("[]"));
        assertTrue(codec.parse(JsonOps.INSTANCE, legacy).isError());
    }

    @Test
    void overlappingTagsFormASetAndNewRegistryEntriesAreVisible() {
        ResourceKey<Registry<String>> key = ResourceKey.createRegistryKey(Identifier.parse("test:kind"));
        var registry = new MappedRegistry<>(key, Lifecycle.stable());
        var all = new AnyHolderSet<>(registry);
        var a = Registry.registerForHolder(registry, ResourceKey.create(key, Identifier.parse("test:a")), "a");
        var b = Registry.registerForHolder(registry, ResourceKey.create(key, Identifier.parse("test:b")), "b");
        var tag = TagKey.create(key, Identifier.parse("test:pair"));
        registry.bindTags(Map.of(tag, List.of(a, b)));
        registry.freeze();
        var pair = registry.getOrThrow(tag);
        var union = new OrHolderSet<>(List.of(pair, HolderSet.direct(b)));
        assertTrue(union.isBound());
        assertTrue(union.contains(b));
        assertEquals(List.of(a, b), union.stream().toList());
        assertTrue(all.contains(a));
        assertEquals(2, all.size());
    }
}
