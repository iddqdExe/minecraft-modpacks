package mekanism.recipe;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.serialization.JsonOps;
import io.netty.buffer.Unpooled;
import io.netty.handler.codec.DecoderException;
import io.netty.handler.codec.EncoderException;
import java.util.List;
import mekanism.TestBootstrap;
import mekanism.api.chemical.ChemicalIds;
import mekanism.api.chemical.ChemicalSerializationHelper;
import mekanism.api.chemical.ChemicalStackTemplate;
import mekanism.api.chemical.ChemicalResource;
import mekanism.api.chemical.ChemicalStack;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.RegistryOps;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import static mekanism.TestChemicals.*;
import static org.junit.jupiter.api.Assertions.*;

class ChemicalCodecTest {
    @BeforeAll
    static void bootstrap() {
        TestBootstrap.init();
    }

    @Test
    void stackResolvesAgainstTheNextWorldWithTheSameKey() {
        var first = world(0xFFBB1122);
        var second = world(0xFF000033);
        var stack = resource(first, REDSTONE).toStack(10);
        var encoded = ChemicalStack.CODEC.encodeStart(RegistryOps.create(JsonOps.INSTANCE, first), stack).getOrThrow();
        var copy = ChemicalStack.CODEC.parse(RegistryOps.create(JsonOps.INSTANCE, second), encoded).getOrThrow();
        assertEquals(10, copy.amount());
        assertEquals(REDSTONE, copy.typeHolder().unwrapKey().orElseThrow().identifier());
        assertEquals(0xFF000033, copy.typeHolder().value().tint());
        assertNotSame(stack.typeHolder(), copy.typeHolder());
        assertSame(ChemicalResource.EMPTY, resource(second, ChemicalIds.EMPTY.identifier()));
    }

    @Test
    void emptyUnknownAndInvalidAmountsCannotBecomeRecipeOutputs() {
        var access = world(-1);
        var ops = RegistryOps.create(JsonOps.INSTANCE, access);
        assertSame(ChemicalStack.EMPTY, ChemicalStack.OPTIONAL_CODEC.parse(ops, new JsonObject()).getOrThrow());
        assertThrows(IllegalStateException.class, () -> resource(access, Identifier.parse("mekanism:unknown")));
        for (String id : List.of("mekanism:empty", "mekanism:unknown")) {
            var json = JsonParser.parseString("{\"id\":\"" + id + "\",\"amount\":1}");
            assertTrue(ChemicalStack.CODEC.parse(ops, json).error().isPresent(), id);
        }
        for (int amount : List.of(-1, 0)) {
            var json = JsonParser.parseString("{\"id\":\"mekanism:redstone\",\"amount\":" + amount + "}");
            assertTrue(ChemicalStack.CODEC.parse(ops, json).error().isPresent());
        }
        // Результат рецепта оригинала — неизменяемый ChemicalStackTemplate.
        assertThrows(IllegalStateException.class, () -> new ChemicalStackTemplate(ChemicalResource.EMPTY.typeHolder(), 1));
        assertThrows(IllegalArgumentException.class, () -> resource(access, REDSTONE).toStack(-1));
    }

    @Test
    void networkCodecKeepsMaxIntAndDistinguishesEmptyTanksFromInvalidRecipes() {
        var access = world(-1);
        var stack = resource(access, REDSTONE).toStack(Integer.MAX_VALUE);
        var bytes = new RegistryFriendlyByteBuf(Unpooled.buffer(), access);
        try {
            ChemicalStack.OPTIONAL_STREAM_CODEC.encode(bytes, ChemicalStack.EMPTY);
            ChemicalStack.STREAM_CODEC.encode(bytes, stack);
            assertSame(ChemicalStack.EMPTY, ChemicalStack.OPTIONAL_STREAM_CODEC.decode(bytes));
            assertEquals(stack, ChemicalStack.STREAM_CODEC.decode(bytes));
            assertFalse(bytes.isReadable());
            assertThrows(EncoderException.class, () -> ChemicalStack.STREAM_CODEC.encode(bytes, ChemicalStack.EMPTY));
            bytes.writeVarInt(0);
            assertThrows(DecoderException.class, () -> ChemicalStack.STREAM_CODEC.decode(bytes));
            bytes.writeVarInt(-1);
            assertThrows(DecoderException.class, () -> ChemicalStack.OPTIONAL_STREAM_CODEC.decode(bytes));
        } finally {
            bytes.release();
        }
    }

    @Test
    void registryCodecPreservesExplicitBarColorAndRejectsBadTypes() {
        var basic = JsonParser.parseString("""
                {"type":"mekanism:basic","icon":"mekanism:bio","tint":"#ffffffff",
                 "color_representation":"#ff5a4630","light_level":3}
                """);
        world(-1);
        var codec = ChemicalSerializationHelper.DIRECT_CODEC;
        var chemical = codec.parse(JsonOps.INSTANCE, basic).getOrThrow();
        assertEquals(0xFFFFFFFF, chemical.tint());
        assertEquals(0xFF5A4630, chemical.colorRepresentation());
        assertEquals(3, chemical.lightLevel());
        var encoded = codec.encodeStart(JsonOps.INSTANCE, chemical).getOrThrow();
        assertEquals(chemical, codec.parse(JsonOps.INSTANCE, encoded).getOrThrow());
        basic.getAsJsonObject().addProperty("light_level", 16);
        assertTrue(codec.parse(JsonOps.INSTANCE, basic).error().isPresent());
        basic.getAsJsonObject().addProperty("light_level", 3);
        basic.getAsJsonObject().addProperty("type", "mekanism:unknown");
        assertTrue(codec.parse(JsonOps.INSTANCE, basic).error().isPresent());
    }
}
