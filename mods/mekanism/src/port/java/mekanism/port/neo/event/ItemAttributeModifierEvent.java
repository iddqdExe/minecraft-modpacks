package mekanism.port.neo.event;

import mekanism.port.bus.api.Event;
import net.minecraft.core.Holder;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemAttributeModifiers;

public final class ItemAttributeModifierEvent extends Event {
    private final ItemStack stack;
    private ItemAttributeModifiers modifiers;

    public ItemAttributeModifierEvent(ItemStack stack, ItemAttributeModifiers modifiers) {
        this.stack = stack;
        this.modifiers = modifiers;
    }

    public ItemStack getItemStack() { return stack; }
    public ItemAttributeModifiers getModifiers() { return modifiers; }

    public void addModifier(Holder<Attribute> attribute, AttributeModifier modifier, EquipmentSlotGroup slot) {
        modifiers = modifiers.withModifierAdded(attribute, modifier, slot);
    }

    public void replaceModifier(Holder<Attribute> attribute, AttributeModifier modifier, EquipmentSlotGroup slot) {
        // Vanilla исключает старую запись с тем же атрибутом и id перед добавлением новой.
        modifiers = modifiers.withModifierAdded(attribute, modifier, slot);
    }
}
