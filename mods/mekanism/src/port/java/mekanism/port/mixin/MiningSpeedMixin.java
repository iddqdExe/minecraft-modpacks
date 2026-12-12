package mekanism.port.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import mekanism.port.neo.common.NeoForge;
import mekanism.port.neo.event.entity.player.PlayerEvent.BreakSpeed;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(Player.class)
abstract class MiningSpeedMixin {
    @ModifyReturnValue(method = "getDestroySpeed", at = @At("RETURN"))
    private float mekanism$breakSpeed(float vanilla, BlockState state) {
        var event = new BreakSpeed((Player) (Object) this, state, BreakSpeed.position(), vanilla);
        return NeoForge.EVENT_BUS.post(event).isCanceled() ? 0 : event.getNewSpeed();
    }
}
