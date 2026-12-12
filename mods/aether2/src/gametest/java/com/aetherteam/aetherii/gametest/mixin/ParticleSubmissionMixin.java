package com.aetherteam.aetherii.gametest.mixin;

import com.aetherteam.aetherii.gametest.client.ParticleChecks;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.particles.ParticleOptions;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ClientLevel.class)
abstract class ParticleSubmissionMixin {
    @Inject(method = "addParticle(Lnet/minecraft/core/particles/ParticleOptions;DDDDDD)V", at = @At("HEAD"))
    private void aether_ii$observe(ParticleOptions type, double x, double y, double z, double dx, double dy, double dz,
                                   CallbackInfo callback) {
        ParticleChecks.observe(type, x, y, z);
    }
}
