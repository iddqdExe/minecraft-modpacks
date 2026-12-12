package com.aetherteam.aetherii.mixin.mixins.common;

import com.aetherteam.aetherii.item.miscellaneous.bucket.SkyrootBucketItem;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BucketItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.BucketPickup;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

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

    @WrapOperation(method = "use", at = @At(value = "INVOKE", target =
            "Lnet/minecraft/world/item/BucketItem;getEmptySuccessItem(Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/entity/player/Player;)Lnet/minecraft/world/item/ItemStack;"))
    private ItemStack aether_ii$remainder(ItemStack stack, Player user, Operation<ItemStack> vanilla) {
        return (Object) this instanceof SkyrootBucketItem ? SkyrootBucketItem.getEmptySuccessItem(stack, user)
                : vanilla.call(stack, user);
    }
}
