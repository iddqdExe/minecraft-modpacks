package mekanism.port.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import mekanism.port.neo.common.ItemHooks;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(ItemEntity.class)
abstract class MekanismItemEntityMixin {
    @WrapOperation(method = "hurtServer", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/item/ItemStack;onDestroyed(Lnet/minecraft/world/entity/item/ItemEntity;)V"))
    private void mekanism$dropContents(ItemStack stack, ItemEntity entity, Operation<Void> original, @Local(argsOnly = true) DamageSource source) {
        if (stack.getItem() instanceof ItemHooks.Destroyed item) {
            item.onDestroyed(entity, source);
        } else {
            original.call(stack, entity);
        }
    }
}
