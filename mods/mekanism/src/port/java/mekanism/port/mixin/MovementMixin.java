package mekanism.port.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import mekanism.port.neo.common.NeoForge;
import mekanism.port.neo.event.entity.living.LivingEvent.LivingJumpEvent;
import mekanism.port.neo.event.entity.living.LivingFallEvent;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LivingEntity.class)
abstract class MovementMixin {
    // Здесь уже учтена высота последнего импульса. У пассажиров своя экипировка и свой расчёт.
    @WrapOperation(method = "causeFallDamage", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/LivingEntity;calculateFallDamage(DF)I"))
    private int mekanism$fall(LivingEntity entity, double distance, float multiplier, Operation<Integer> calculate) {
        if (entity.level().isClientSide()) return calculate.call(entity, distance, multiplier);
        var event = NeoForge.EVENT_BUS.post(new LivingFallEvent(entity, distance, multiplier));
        return event.isCanceled() ? 0 : calculate.call(entity, event.getDistance(), event.getDamageMultiplier());
    }

    // Не срабатывает на раннем выходе при нулевой силе прыжка. Клиент предсказывает движение.
    @Inject(method = "jumpFromGround", at = @At("TAIL"))
    private void mekanism$jump(CallbackInfo ci) {
        NeoForge.EVENT_BUS.post(new LivingJumpEvent((LivingEntity) (Object) this));
    }
}
