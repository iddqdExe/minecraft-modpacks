package mekanism.port.neo.fluids.crafting;

import java.util.List;
import mekanism.port.neo.fluids.FluidStack;
import net.minecraft.core.HolderSet;
import net.minecraft.world.item.crafting.display.SlotDisplay;
import net.minecraft.world.level.material.Fluid;

/** Альтернативные ингредиенты. Объединение типов подходит для индекса, сами компоненты проверяются у детей. */
public record CompoundFluidIngredient(List<FluidIngredient> children) implements FluidIngredient {
    public CompoundFluidIngredient {
        children = List.copyOf(children);
        if (children.isEmpty()) throw new IllegalArgumentException("Expected at least one fluid ingredient");
    }

    @Override
    public HolderSet<Fluid> fluidSet() {
        return HolderSet.direct(children.stream().flatMap(child -> child.fluidSet().stream()).distinct().toList());
    }

    @Override
    public boolean test(FluidStack stack) {
        return children.stream().anyMatch(child -> child.test(stack));
    }

    @Override
    public SlotDisplay display() {
        return new SlotDisplay.Composite(children.stream().map(FluidIngredient::display).toList());
    }
}
