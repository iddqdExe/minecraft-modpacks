package mekanism.port.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import mekanism.port.neo.common.ItemHooks;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.PowderSnowBlock;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(PowderSnowBlock.class)
abstract class MekanismSnowMixin {
    @ModifyReturnValue(method = "canEntityWalkOnPowderSnow", at = @At("RETURN"))
    private static boolean mekanism$boots(boolean original, Entity entity) {
        if (!original && entity instanceof LivingEntity living) {
            ItemStack boots = living.getItemBySlot(EquipmentSlot.FEET);
            return boots.getItem() instanceof ItemHooks.Snow item && item.canWalkOnPowderedSnow(boots, living);
        }
        return original;
    }
}
