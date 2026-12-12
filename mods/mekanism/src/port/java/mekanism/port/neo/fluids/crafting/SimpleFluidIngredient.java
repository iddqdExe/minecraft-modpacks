package mekanism.port.neo.fluids.crafting;

import net.minecraft.core.HolderSet;
import net.minecraft.world.level.material.Fluid;

public record SimpleFluidIngredient(HolderSet<Fluid> fluidSet) implements FluidIngredient {}
