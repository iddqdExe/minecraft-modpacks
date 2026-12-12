package rearth.oritech.mixin;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import rearth.oritech.port.neo.fluids.EntityFluidPhysics;

/** Порт: движение в жидкостях Oritech через FluidType.move, как LivingEntity.travel NeoForge. */
@Mixin(LivingEntity.class)
public abstract class LivingEntityFluidMixin {
    @Shadow
    protected boolean jumping;

    @Shadow
    protected abstract double getEffectiveGravity();

    @Inject(method = "travel", at = @At("HEAD"), cancellable = true)
    private void oritech$travelInOritechFluid(Vec3 input, CallbackInfo ci) {
        var self = (LivingEntity) (Object) this;
        if (!self.isAffectedByFluids()) return;
        var type = EntityFluidPhysics.typeAt(self, 0);
        if (type == null || self.canStandOnFluid(self.level().getFluidState(self.blockPosition()))) return;
        // NeoForge jumpInFluid: прыжок в жидкости, где можно плыть, поднимает, как в воде
        if (jumping && type.canSwim(self)) self.setDeltaMovement(self.getDeltaMovement().add(0, 0.04, 0));
        if (type.move(self, input, getEffectiveGravity())) ci.cancel();
    }
}
