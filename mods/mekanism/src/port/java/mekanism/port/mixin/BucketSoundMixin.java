package mekanism.port.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import java.util.Optional;
import mekanism.port.neo.fluids.StatefulBucketPickup;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.item.BucketItem;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(BucketItem.class)
abstract class BucketSoundMixin {
    @ModifyExpressionValue(method = "use", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/level/block/BucketPickup;getPickupSound()Ljava/util/Optional;"))
    private Optional<SoundEvent> mekanism$pickup(Optional<SoundEvent> original, @Local(ordinal = 1) BlockState before) {
        return before.getBlock() instanceof StatefulBucketPickup block ? block.getPickupSound(before) : original;
    }
}
