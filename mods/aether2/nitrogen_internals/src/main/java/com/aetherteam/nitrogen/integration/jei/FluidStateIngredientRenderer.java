package com.aetherteam.nitrogen.integration.jei;

import mezz.jei.api.fabric.ingredients.fluids.IJeiFluidIngredient;
import mezz.jei.api.helpers.IPlatformFluidHelper;
import mezz.jei.api.ingredients.IIngredientRenderer;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariantAttributes;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

public record FluidStateIngredientRenderer<T>(IPlatformFluidHelper<T> fluidHelper) implements IIngredientRenderer<T> {
    @Override
    public void render(GuiGraphicsExtractor graphics, @Nullable T ingredient) {
    }

    // Kept only because JEI still declares this overload abstract; JEI calls the context-aware overload below
    @Override
    @SuppressWarnings("removal")
    public List<Component> getTooltip(T ingredient, TooltipFlag tooltipFlag) {
        return this.getTooltip(ingredient, Item.TooltipContext.EMPTY, null, tooltipFlag);
    }

    @Override
    public List<Component> getTooltip(T ingredient, Item.TooltipContext tooltipContext, @Nullable Player player, TooltipFlag tooltipFlag) {
        List<Component> components = new ArrayList<>();
        if (ingredient instanceof IJeiFluidIngredient fluidIngredient) {
            Fluid fluid = fluidIngredient.getFluidVariant().getFluid();
            if (fluid.isSame(Fluids.EMPTY)) {
                return List.of();
            }

            Component displayName = FluidVariantAttributes.getName(fluidIngredient.getFluidVariant());
            components.add(displayName);

            if (tooltipFlag.isAdvanced()) {
                Identifier resourceLocation = BuiltInRegistries.FLUID.getKey(fluid);
                if (resourceLocation != null && resourceLocation != BuiltInRegistries.FLUID.getDefaultKey()) {
                    MutableComponent advancedId = Component.literal(resourceLocation.toString())
                        .withStyle(ChatFormatting.DARK_GRAY);
                    components.add(advancedId);
                }
            }
        }
        return components;
    }
}
