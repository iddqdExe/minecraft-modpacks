package mekanism.port.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import mekanism.port.neo.common.ItemHooks;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(LivingEntity.class)
abstract class MekanismGlideMixin {
    @WrapOperation(method = "updateFallFlying", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/item/ItemStack;hurtAndBreak(ILnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/world/entity/EquipmentSlot;)V"))
    private void mekanism$glideCost(ItemStack stack, int damage, LivingEntity entity, EquipmentSlot slot, Operation<Void> original) {
        if (stack.getItem() instanceof ItemHooks.Glide item) {
            item.onGlideDamage(stack, entity, slot);
        } else {
            original.call(stack, damage, entity, slot);
        }
    }
}
