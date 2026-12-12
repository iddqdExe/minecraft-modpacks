package com.aetherteam.aetherii.item.components;

import com.aetherteam.aetherii.item.equipment.EquipmentUtil;
import com.aetherteam.aetherii.mixin.mixins.common.accessor.AttributeMapAccessor;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import com.aetherteam.aetherii.item.AttributeTooltipUtil;
import org.jetbrains.annotations.Nullable;

import java.util.function.Consumer;
import java.util.Map;

public record ArmorSet(TagKey<Item> armor) {
    public static final Codec<ArmorSet> CODEC = RecordCodecBuilder.create((builder) -> builder.group(
            TagKey.codec(Registries.ITEM).fieldOf("armor").forGetter(ArmorSet::armor)
    ).apply(builder, ArmorSet::new));
    public static final StreamCodec<RegistryFriendlyByteBuf, ArmorSet> STREAM_CODEC = StreamCodec.composite(
            TagKey.streamCodec(Registries.ITEM), ArmorSet::armor,
            ArmorSet::new);

    public static void addAbilityAttributeTooltip(ItemStack stack, Consumer<Component> lines, @Nullable Player player) {
        ArmorSet set = stack.get(AetherIIDataComponents.ARMOR_SET);
        if (set == null || player == null || EquipmentUtil.getEquipment(player).stream().noneMatch(item -> item.is(stack.getItem()))) return;

        String path = set.armor().location().getPath();
        String name = path.substring(path.lastIndexOf('/') + 1);
        for (Map.Entry<Holder<Attribute>, AttributeInstance> entry : ((AttributeMapAccessor) player.getAttributes()).aether_ii$getAttributes().entrySet()) {
            for (AttributeModifier modifier : entry.getValue().getModifiers()) {
                String id = modifier.id().getPath();
                if (id.startsWith("armor_set.ability.") && id.contains(name)) {
                    AttributeTooltipUtil.addModifierTooltip(stack, lines, player, player.registryAccess(), entry.getKey(), modifier);
                }
            }
        }
    }
}
