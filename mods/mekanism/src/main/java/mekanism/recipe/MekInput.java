package mekanism.recipe;

import mekanism.api.chemical.ChemicalResource;
import mekanism.api.chemical.ChemicalStack;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeInput;

/** Проверка допустимости слота отличается от проверки полной порции для обработки. */
public record MekInput(ItemStack item, ChemicalStack chemical, boolean probe) implements RecipeInput {
    public MekInput(ItemStack item, ChemicalStack chemical) {
        this(item, chemical, false);
    }

    static MekInput probe(ItemStack item, ChemicalResource resource) {
        return new MekInput(item, resource.toStack(1), true);
    }

    @Override
    public ItemStack getItem(int slot) {
        if (slot != 0) throw new IndexOutOfBoundsException(slot);
        return item;
    }

    @Override
    public int size() {
        return 1;
    }

    @Override
    public boolean isEmpty() {
        return item.isEmpty() && chemical.isEmpty();
    }
}
