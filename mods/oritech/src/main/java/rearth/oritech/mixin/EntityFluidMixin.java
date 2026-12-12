package rearth.oritech.mixin;

import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import rearth.oritech.port.neo.fluids.EntityFluidPhysics;

/** Порт: жидкости Oritech гасят высоту падения и тушат огонь по свойствам FluidType, как Entity NeoForge. */
@Mixin(Entity.class)
public abstract class EntityFluidMixin {
    @Inject(method = "updateFluidInteraction", at = @At("RETURN"))
    private void oritech$applyOritechFluidEffects(CallbackInfoReturnable<Boolean> cir) {
        var self = (Entity) (Object) this;
        var type = EntityFluidPhysics.typeAt(self, 0);
        if (type == null) return;
        self.fallDistance *= type.getFallDistanceModifier(self);
        if (type.canExtinguish(self)) self.clearFire();
    }
}
