package com.aetherteam.aetherii.mixin.mixins.common;

import com.aetherteam.aetherii.item.miscellaneous.bucket.SkyrootBucketItem;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.llamalad7.mixinextras.sugar.ref.LocalRef;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BucketItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.BucketPickup;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

import java.util.function.Consumer;

@Mixin(BucketItem.class)
abstract class SkyrootBucketMixin {
    // В 26.3 emptyContents проверяет контейнер сам и при отказе пробует соседнюю клетку.
    // Передаём этот результат обратно в use для checkExtraContent и критерия PLACED_BLOCK.
    @Unique
    private static final ScopedValue<Consumer<BlockHitResult>> aether_ii$pourTarget = ScopedValue.newInstance();

    @WrapOperation(method = "use", at = @At(value = "INVOKE", target =
            "Lnet/minecraft/world/item/BucketItem;emptyContents(Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/world/level/Level;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/phys/BlockHitResult;)Z"))
    private boolean aether_ii$pour(BucketItem bucket, LivingEntity user, Level world, BlockPos pos, BlockHitResult hit,
                                    Operation<Boolean> pour, @Local(ordinal = 2) LocalRef<BlockPos> target) {
        if (bucket instanceof SkyrootBucketItem && pos.equals(hit.getBlockPos())) {
            return ScopedValue.where(aether_ii$pourTarget, rejected -> {
                if (rejected == hit) target.set(pos.relative(hit.getDirection()));
            }).call(() -> pour.call(bucket, user, world, pos, hit));
        }
        return pour.call(bucket, user, world, pos, hit);
    }

    @ModifyExpressionValue(method = "emptyContents", at = @At(value = "INVOKE", target =
            "Lnet/minecraft/world/level/block/LiquidBlockContainer;canPlaceLiquid(Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/world/level/BlockGetter;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/world/level/material/Fluid;)Z"))
    private boolean aether_ii$container(boolean accepted, @Local(argsOnly = true) BlockHitResult hit) {
        if (!accepted && hit != null && aether_ii$pourTarget.isBound()) {
            aether_ii$pourTarget.get().accept(hit);
        }
        return accepted;
    }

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
