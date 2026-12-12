package mekanism.port.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import mekanism.port.neo.common.ItemHooks;
import net.minecraft.world.entity.monster.piglin.PiglinAi;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(PiglinAi.class)
abstract class MekanismPiglinMixin {
    @ModifyReturnValue(method = "isBarterCurrency", at = @At("RETURN"))
    private static boolean mekanism$currency(boolean original, ItemStack stack) {
        return original || stack.getItem() instanceof ItemHooks.Barter item && item.isPiglinCurrency(stack);
    }
}
