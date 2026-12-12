package rearth.oritech.mixin;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import rearth.oritech.util.LaserMachinePlayer;

/** Порт: замена LivingDropsEvent и LivingExperienceDropEvent NeoForge для жертв лазера Эндерика. */
@Mixin(LivingEntity.class)
public abstract class LivingEntityDropsMixin {
    @Inject(method = "dropAllDeathLoot", at = @At("HEAD"))
    private void oritech$startLaserCapture(ServerLevel level, DamageSource source, CallbackInfo ci) {
        if (source.getEntity() instanceof LaserMachinePlayer) {
            LaserMachinePlayer.startCapture((LivingEntity) (Object) this);
        }
    }

    @Inject(method = "dropAllDeathLoot", at = @At("RETURN"))
    private void oritech$finishLaserCapture(ServerLevel level, DamageSource source, CallbackInfo ci) {
        if (source.getEntity() instanceof LaserMachinePlayer player) {
            LaserMachinePlayer.finishCapture((LivingEntity) (Object) this, player);
        }
    }

    @Inject(method = "dropExperience", at = @At("HEAD"), cancellable = true)
    private void oritech$noLaserExperience(ServerLevel level, Entity killer, CallbackInfo ci) {
        if (killer instanceof LaserMachinePlayer) {
            ci.cancel();
        }
    }
}
