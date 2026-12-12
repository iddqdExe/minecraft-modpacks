package mekanism.port.mixin;

import mekanism.port.neo.common.NeoForge;
import mekanism.port.neo.event.tick.EntityTickEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ServerLevel.class)
abstract class EntityTickMixin {
    // Только состоявшиеся тики. Хвост метода был бы уже после пассажиров или даже при пропуске rideTick.
    @Inject(method = "tickNonPassenger", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/Entity;tick()V", shift = At.Shift.AFTER))
    private void mekanism$afterTick(Entity entity, CallbackInfo ci) {
        NeoForge.EVENT_BUS.post(new EntityTickEvent.Post(entity));
    }

    @Inject(method = "tickPassenger", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/Entity;rideTick()V", shift = At.Shift.AFTER))
    private void mekanism$afterRide(Entity vehicle, Entity passenger, CallbackInfo ci) {
        NeoForge.EVENT_BUS.post(new EntityTickEvent.Post(passenger));
    }
}
