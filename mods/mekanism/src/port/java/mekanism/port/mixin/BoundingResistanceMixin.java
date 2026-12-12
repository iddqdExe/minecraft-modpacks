package mekanism.port.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import mekanism.common.block.BlockBounding;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.ExplosionDamageCalculator;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(ExplosionDamageCalculator.class)
abstract class BoundingResistanceMixin {
    // Меняем только сопротивление блока. Ваниль по-прежнему учитывает жидкость в данной позиции.
    @ModifyExpressionValue(method = "getBlockExplosionResistance", at = @At(value = "INVOKE",
          target = "Lnet/minecraft/world/level/block/Block;getExplosionResistance()F"))
    private float mekanism$boundingResistance(float original, @Local(argsOnly = true) BlockGetter world,
          @Local(argsOnly = true) BlockPos pos, @Local(argsOnly = true) BlockState state) {
        if (state.getBlock() instanceof BlockBounding) {
            BlockPos main = BlockBounding.getMainBlockPos(world, pos);
            if (main != null) {
                return world.getBlockState(main).getBlock().getExplosionResistance();
            }
        }
        return original;
    }
}
