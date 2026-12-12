package com.aetherteam.aetherii.inventory;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.stats.RecipeBookSettings;
import net.minecraft.world.inventory.RecipeBookType;

import java.util.List;

/** Три независимые пары флагов в стабильном порядке, без привязки к ordinal других модов. */
public final class AetherBookSettings {
    private static final List<RecipeBookType> TYPES = List.of(AetherIIRecipeBookTypes.ALTAR,
            AetherIIRecipeBookTypes.AMBER_HOURGLASS, AetherIIRecipeBookTypes.ALKAHEST_PURIFIER);

    private AetherBookSettings() {}

    public static boolean owns(RecipeBookType type) {
        return TYPES.contains(type);
    }

    private static int flags(RecipeBookSettings books) {
        int bits = 0;
        for (int i = 0; i < TYPES.size(); i++) {
            var value = books.getSettings(TYPES.get(i));
            if (value.open()) bits |= 1 << (i * 2);
            if (value.filtering()) bits |= 2 << (i * 2);
        }
        return bits;
    }

    private static RecipeBookSettings apply(RecipeBookSettings books, int bits) {
        for (int i = 0; i < TYPES.size(); i++) {
            books.setOpen(TYPES.get(i), (bits & (1 << (i * 2))) != 0);
            books.setFiltering(TYPES.get(i), (bits & (2 << (i * 2))) != 0);
        }
        return books;
    }

    public static void copy(RecipeBookSettings from, RecipeBookSettings into) {
        apply(into, flags(from));
    }

    public static MapCodec<RecipeBookSettings> persistent(MapCodec<RecipeBookSettings> vanilla) {
        return RecordCodecBuilder.mapCodec(instance -> instance.group(
                vanilla.forGetter((RecipeBookSettings settings) -> settings),
                Codec.intRange(0, 63).optionalFieldOf("aether_ii:recipe_books", 0).forGetter(AetherBookSettings::flags)
        ).apply(instance, AetherBookSettings::apply));
    }

    public static StreamCodec<FriendlyByteBuf, RecipeBookSettings> synced(StreamCodec<FriendlyByteBuf, RecipeBookSettings> vanilla) {
        return StreamCodec.composite(vanilla, settings -> settings,
                ByteBufCodecs.VAR_INT, AetherBookSettings::flags, AetherBookSettings::apply);
    }
}
