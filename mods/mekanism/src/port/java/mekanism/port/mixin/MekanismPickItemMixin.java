package mekanism.port.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import mekanism.port.neo.common.ItemHooks;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(Inventory.class)
abstract class MekanismPickItemMixin {
    @WrapOperation(method = "getSuitableHotbarSlot", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/ItemStack;isEnchanted()Z"))
    private boolean mekanism$protectModules(ItemStack stack, Operation<Boolean> original, @Local(ordinal = 1) int slot) {
        if (stack.getItem() instanceof ItemHooks.PickProtection item) {
            return item.isNotReplaceableByPickAction(stack, ((Inventory) (Object) this).player, slot);
        }
        return original.call(stack);
    }
}
