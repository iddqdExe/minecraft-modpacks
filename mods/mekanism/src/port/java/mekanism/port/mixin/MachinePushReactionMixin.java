package mekanism.port.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import mekanism.common.block.BlockMekanism;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.PushReaction;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(BlockBehaviour.BlockStateBase.class)
abstract class MachinePushReactionMixin {
    @ModifyReturnValue(method = "getPistonPushReaction", at = @At("RETURN"))
    private PushReaction mekanism$movement(PushReaction reaction) {
        var state = (BlockState) (Object) this;
        return state.getBlock() instanceof BlockMekanism && state.hasBlockEntity() ? PushReaction.IMMOVEABLE : reaction;
    }
}
