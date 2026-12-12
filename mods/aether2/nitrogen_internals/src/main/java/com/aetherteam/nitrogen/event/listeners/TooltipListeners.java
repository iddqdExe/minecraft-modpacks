package com.aetherteam.nitrogen.event.listeners;

import com.aetherteam.nitrogen.Nitrogen;
import net.fabricmc.fabric.api.client.item.v1.ItemTooltipCallback;
import net.minecraft.client.Minecraft;
import net.minecraft.locale.Language;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class TooltipListeners {
    public static final Map<Holder<Item>, TooltipPredicate> PREDICATES = new HashMap<>();

    public static void init() {
        ItemTooltipCallback.EVENT.register((stack, context, type, lines) -> {
            Player player = Minecraft.getInstance().player;
            addAbilityTooltips(player, stack, lines, context);
        });
    }

    public static void addAbilityTooltips(Player player, ItemStack stack, List<Component> components, Item.TooltipContext context) {
        for (int i = 1; i <= 5; i++) {
            String string = stack.getItem().getDescriptionId() + "." + Nitrogen.MODID + ".ability.tooltip." + i;
            if (Language.getInstance().has(string)) {
                Component component = Component.translatable(string);
                if (PREDICATES.containsKey(stack.typeHolder())) {
                    component = PREDICATES.get(stack.typeHolder()).override(player, stack, components, context, component);
                }
                components.add(i, component);
            }
        }
    }

    @FunctionalInterface
    public interface TooltipPredicate {
        Component override(Player player, ItemStack stack, List<Component> components, Item.TooltipContext context, Component component);
    }
}
