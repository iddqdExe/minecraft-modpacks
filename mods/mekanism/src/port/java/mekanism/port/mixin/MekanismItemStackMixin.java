package mekanism.port.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import mekanism.common.item.interfaces.IHasConditionalAttributes;
import mekanism.port.neo.common.ItemHooks;
import mekanism.port.neo.common.NeoForge;
import mekanism.port.neo.event.ItemAttributeModifierEvent;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.minecraft.world.level.Level;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ItemStack.class)
abstract class MekanismItemStackMixin {
    // Обе перегрузки, для применения к сущности и показа в подсказке.
    @ModifyExpressionValue(method = "forEachModifier", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/item/ItemStack;getOrDefault(Lnet/minecraft/core/component/DataComponentType;Ljava/lang/Object;)Ljava/lang/Object;"), require = 2)
    private Object mekanism$attributes(Object original) {
        ItemStack stack = (ItemStack) (Object) this;
        if (stack.getItem() instanceof IHasConditionalAttributes) {
            return NeoForge.EVENT_BUS.post(new ItemAttributeModifierEvent(stack, (ItemAttributeModifiers) original)).getModifiers();
        }
        return original;
    }

    @Inject(method = "inventoryTick", at = @At("RETURN"))
    private void mekanism$clientTick(Level level, Entity entity, @Nullable EquipmentSlot slot, CallbackInfo ci) {
        ItemStack stack = (ItemStack) (Object) this;
        if (level.isClientSide() && !stack.isEmpty() && stack.getItem() instanceof ItemHooks.ClientTick item) {
            item.clientInventoryTick(stack, level, entity, slot);
        }
    }
}
