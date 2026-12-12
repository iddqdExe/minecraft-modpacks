package mekanism.port.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import mekanism.common.block.BlockBounding;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Explosion;
import net.minecraft.world.level.ExplosionDamageCalculator;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FluidState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(ExplosionDamageCalculator.class)
abstract class BoundingResistanceMixin {
    // Меняем только сопротивление блока. Вклад жидкости в расчёт оставляем Minecraft.
    @ModifyExpressionValue(method = "getBlockExplosionResistance", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/level/block/Block;getExplosionResistance()F"))
    private float mekanism$mainResistance(float base, Explosion explosion, BlockGetter world, BlockPos pos,
            BlockState state, FluidState fluid) {
        if (state.getBlock() instanceof BlockBounding) {
            var main = BlockBounding.getMainBlockPos(world, pos);
            if (main != null) return world.getBlockState(main).getBlock().getExplosionResistance();
        }
        return base;
    }
}
