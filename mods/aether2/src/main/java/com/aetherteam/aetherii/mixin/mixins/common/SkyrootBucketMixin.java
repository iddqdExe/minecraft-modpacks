package com.aetherteam.aetherii.mixin.mixins.common;

import com.aetherteam.aetherii.item.miscellaneous.bucket.SkyrootBucketItem;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BucketItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.BucketPickup;
import net.minecraft.world.level.block.LiquidBlockContainer;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(BucketItem.class)
abstract class SkyrootBucketMixin {
    @WrapOperation(method = "use", at = @At(value = "INVOKE", target =
            "Lnet/minecraft/world/level/block/BucketPickup;pickupBlock(Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/world/level/LevelAccessor;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/state/BlockState;)Lnet/minecraft/world/item/ItemStack;"))
    private ItemStack aether_ii$fill(BucketPickup source, LivingEntity user, LevelAccessor world, BlockPos pos,
                                     BlockState state, Operation<ItemStack> pickup) {
        if (!((Object) this instanceof SkyrootBucketItem bucket)) return pickup.call(source, user, world, pos, state);
        if (!bucket.accepts(state, world.getFluidState(pos))) return ItemStack.EMPTY;
        return SkyrootBucketItem.swapBucketType(pickup.call(source, user, world, pos, state));
    }

    // В 26.3 третья позиция в use — место выливания, общее для жидкости и критерия достижения.
    @ModifyVariable(method = "use", at = @At("STORE"), ordinal = 2)
    private BlockPos aether_ii$target(BlockPos target, @Local BlockHitResult hit, @Local Level level, @Local Player player) {
        if (!((Object) this instanceof SkyrootBucketItem bucket)) return target;
        var pos = hit.getBlockPos();
        var state = level.getBlockState(pos);
        if (state.getBlock() instanceof LiquidBlockContainer container
                && container.canPlaceLiquid(player, level, pos, state, bucket.content)) return pos;
        return pos.relative(hit.getDirection());
    }

    @WrapOperation(method = "use", at = @At(value = "INVOKE", target =
            "Lnet/minecraft/world/item/BucketItem;getEmptySuccessItem(Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/entity/player/Player;)Lnet/minecraft/world/item/ItemStack;"))
    private ItemStack aether_ii$remainder(ItemStack stack, Player user, Operation<ItemStack> vanilla) {
        return (Object) this instanceof SkyrootBucketItem ? SkyrootBucketItem.getEmptySuccessItem(stack, user)
                : vanilla.call(stack, user);
    }
}
