package com.aetherteam.aetherii.gametest.mixin;

import com.aetherteam.aetherii.gametest.client.AetherClientGameTest;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.client.sounds.SoundEngine;
import net.minecraft.client.sounds.SoundManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(SoundManager.class)
public class MusicPlaybackMixin {
    @Inject(method = "play(Lnet/minecraft/client/resources/sounds/SoundInstance;)Lnet/minecraft/client/sounds/SoundEngine$PlayResult;", at = @At("HEAD"))
    private void recordPlayback(SoundInstance sound, CallbackInfoReturnable<SoundEngine.PlayResult> cir) {
        AetherClientGameTest.recordMusic(sound);
    }
}
