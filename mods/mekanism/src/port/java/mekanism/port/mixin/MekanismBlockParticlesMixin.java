package mekanism.port.mixin;

import mekanism.client.render.RenderPropertiesProvider;
import mekanism.common.block.BlockMekanism;
import mekanism.common.registries.MekanismBlocks;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ClientLevel.class)
abstract class MekanismBlockParticlesMixin {
    @Inject(method = "addBreakingBlockEffects", at = @At(value = "INVOKE",
          target = "Lnet/minecraft/world/level/block/state/BlockState;getRenderShape()Lnet/minecraft/world/level/block/RenderShape;"), cancellable = true)
    private void mekanism$hit(BlockPos pos, Direction side, boolean playSound, CallbackInfo info) {
        BlockState state = ((ClientLevel) (Object) this).getBlockState(pos);
        if (state.is(MekanismBlocks.BOUNDING_BLOCK) && RenderPropertiesProvider.addHitEffects(state,
              (ClientLevel) (Object) this, pos, side, Minecraft.getInstance().particleEngine)) {
            info.cancel();
        }
    }

    @Inject(method = "addDestroyBlockEffect", at = @At("HEAD"), cancellable = true)
    private void mekanism$destroy(BlockPos pos, BlockState state, CallbackInfo info) {
        if (state.getBlock() instanceof BlockMekanism && state.shouldSpawnTerrainParticles() &&
              RenderPropertiesProvider.addDestroyEffects(state, (ClientLevel) (Object) this, pos, Minecraft.getInstance().particleEngine)) {
            info.cancel();
        }
    }
}
