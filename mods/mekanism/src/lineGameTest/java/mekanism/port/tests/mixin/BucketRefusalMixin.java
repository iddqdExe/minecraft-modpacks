package mekanism.port.tests.mixin;

import mekanism.port.tests.PickupTests;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(LiquidBlock.class)
abstract class BucketRefusalMixin {
    @Inject(method = "pickupBlock", at = @At("HEAD"), cancellable = true)
    private void refuse(LivingEntity owner, LevelAccessor level, BlockPos pos, BlockState state, CallbackInfoReturnable<ItemStack> ci) {
        if (PickupTests.refuse(pos)) ci.setReturnValue(ItemStack.EMPTY);
    }
}
