package mekanism.recipe;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import mekanism.api.chemical.Chemical;
import net.minecraft.core.HolderSet;
import net.minecraft.core.registries.codec.RegistryCodecs;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.PlacementInfo;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeBookCategories;
import net.minecraft.world.item.crafting.RecipeBookCategory;
import net.minecraft.world.level.Level;

public interface MekRecipe extends Recipe<MekInput> {
    record ItemInput(Ingredient ingredient, int count) {
        static final Codec<ItemInput> CODEC = RecordCodecBuilder.create(builder -> builder.group(
                Ingredient.CODEC.fieldOf("ingredient").forGetter(ItemInput::ingredient),
                ExtraCodecs.POSITIVE_INT.fieldOf("count").forGetter(ItemInput::count)
        ).apply(builder, ItemInput::new));

        static final StreamCodec<RegistryFriendlyByteBuf, ItemInput> STREAM_CODEC = StreamCodec.composite(
                Ingredient.CONTENTS_STREAM_CODEC, ItemInput::ingredient,
                ByteBufCodecs.VAR_INT, ItemInput::count, ItemInput::new);

        public ItemInput {
            if (count < 1) throw new IllegalArgumentException("Invalid item count " + count);
        }
    }

    record ChemicalInput(HolderSet<Chemical> ingredient, int amount) {
        static final Codec<ChemicalInput> CODEC = RecordCodecBuilder.create(builder -> builder.group(
                RegistryCodecs.holderSet(Chemical.KEY).fieldOf("ingredient").forGetter(ChemicalInput::ingredient),
                ExtraCodecs.POSITIVE_INT.fieldOf("amount").forGetter(ChemicalInput::amount)
        ).apply(builder, ChemicalInput::new));

        static final StreamCodec<RegistryFriendlyByteBuf, ChemicalInput> STREAM_CODEC = StreamCodec.composite(
                ByteBufCodecs.holderSet(Chemical.KEY), ChemicalInput::ingredient,
                ByteBufCodecs.VAR_INT, ChemicalInput::amount, ChemicalInput::new);

        public ChemicalInput {
            if (amount < 1) throw new IllegalArgumentException("Invalid chemical amount " + amount);
        }
    }

    ItemInput input();

    default int itemCount() {
        return input().count();
    }

    @Override
    default boolean matches(MekInput inv, Level level) {
        return (inv.probe() || inv.item().getCount() >= itemCount()) && input().ingredient().test(inv.item());
    }

    // Конверсия энергии и химии не производит предмет. У инфузии этот метод переопределён.
    @Override
    default ItemStack assemble(MekInput inv) {
        return ItemStack.EMPTY;
    }

    @Override
    default boolean isSpecial() {
        return true;
    }

    @Override
    default boolean showNotification() {
        return false;
    }

    @Override
    default PlacementInfo placementInfo() {
        return PlacementInfo.NOT_PLACEABLE;
    }

    @Override
    default RecipeBookCategory recipeBookCategory() {
        return RecipeBookCategories.CRAFTING_MISC;
    }
}
