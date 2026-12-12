package mekanism.port.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Cancellable;
import com.llamalad7.mixinextras.sugar.Local;
import com.llamalad7.mixinextras.sugar.Share;
import com.llamalad7.mixinextras.sugar.ref.LocalFloatRef;
import com.llamalad7.mixinextras.sugar.ref.LocalRef;
import mekanism.port.neo.common.NeoForge;
import mekanism.port.neo.common.damagesource.DamageContainer;
import mekanism.port.neo.event.entity.living.LivingIncomingDamageEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(LivingEntity.class)
abstract class IncomingDamageMixin {
    @Unique private @Nullable LivingIncomingDamageEvent mekanism$armorEvent;

    // ALLOW_DAMAGE Fabric стоит перед isSleeping. После запроса, но до пробуждения и щита
    // нам уже известен результат всех запретов Fabric независимо от приоритета миксинов.
    @Inject(method = "hurtServer", at = @At(value = "INVOKE",
          target = "Lnet/minecraft/world/entity/LivingEntity;isSleeping()Z", shift = At.Shift.AFTER), cancellable = true)
    private void mekanism$incoming(ServerLevel level, DamageSource source, float damage, CallbackInfoReturnable<Boolean> cir,
          @Share("incoming") LocalRef<LivingIncomingDamageEvent> incoming, @Local(argsOnly = true) LocalFloatRef amount) {
        var container = new DamageContainer(source, damage);
        var event = NeoForge.EVENT_BUS.post(new LivingIncomingDamageEvent((LivingEntity) (Object) this, container));
        if (event.isCanceled()) {
            cir.setReturnValue(false);
        } else {
            incoming.set(event);
            amount.set(container.getNewDamage());
        }
    }

    // В обеих ветках ванили (обычный удар и превышение предыдущего) известна сумма после щита.
    // Контекст действует и в переопределении Player.actuallyHurt. Вложенный удар получает свой.
    @WrapOperation(method = "hurtServer", at = @At(value = "INVOKE",
          target = "Lnet/minecraft/world/entity/LivingEntity;actuallyHurt(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/world/damagesource/DamageSource;F)V"), require = 2)
    private void mekanism$applyDamage(LivingEntity entity, ServerLevel level, DamageSource source, float damage, Operation<Void> original,
          @Share("incoming") LocalRef<LivingIncomingDamageEvent> incoming, @Cancellable CallbackInfoReturnable<Boolean> cir) {
        var event = incoming.get();
        var container = event.getContainer();
        container.setNewDamage(damage);
        var previous = mekanism$armorEvent;
        mekanism$armorEvent = event;
        try {
            original.call(entity, level, source, damage);
        } finally {
            mekanism$armorEvent = previous;
        }
        if (!container.shouldCauseSideEffects()) cir.setReturnValue(false);
    }

    @ModifyReturnValue(method = "getDamageAfterArmorAbsorb", at = @At("RETURN"))
    private float mekanism$afterArmor(float remaining, DamageSource source) {
        var event = mekanism$armorEvent;
        if (event == null || event.getContainer().getSource() != source) return remaining;
        return event.afterArmor(remaining);
    }
}
