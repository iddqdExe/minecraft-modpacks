package mekanism.port.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import mekanism.port.neo.event.entity.player.PlayerEvent.BreakSpeed;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(BlockBehaviour.class)
abstract class MiningPositionMixin {
    @WrapOperation(method = "getDestroyProgress", at = @At(value = "INVOKE",
          target = "Lnet/minecraft/world/entity/player/Player;getDestroySpeed(Lnet/minecraft/world/level/block/state/BlockState;)F"))
    private float mekanism$withPosition(Player player, BlockState state, Operation<Float> speed, @Local(argsOnly = true) BlockPos pos) {
        return BreakSpeed.at(pos, () -> speed.call(player, state));
    }
}
