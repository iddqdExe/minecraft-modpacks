package mekanism.port.tests.mixin;

import mekanism.common.lib.radiation.capability.RadiationEntity;
import mekanism.port.tests.GameplayTests;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(RadiationEntity.class)
abstract class ExposureProbeMixin {
    @Shadow @Final private LivingEntity entity;

    // Доза и урон зависят от случайных чисел. Наблюдаем вызов, не меняя ни случайность, ни результат.
    @Inject(method = "update", at = @At("RETURN"))
    private void countUpdate(CallbackInfo ci) {
        GameplayTests.recordUpdate(entity);
    }
}
