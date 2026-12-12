package mekanism.port.mixin;

import mekanism.client.sound.SoundHandler;
import mekanism.port.core.client.PlaySoundEvent;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.client.sounds.SoundEngine;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(SoundEngine.class)
abstract class SoundEngineMixin {
    @Inject(method = "<init>", at = @At("RETURN"))
    private void mekanism$onSoundSetup(CallbackInfo ci) {
        SoundHandler.onSoundEngineSetup((SoundEngine) (Object) this);
    }

    @ModifyVariable(method = "play", at = @At("HEAD"), argsOnly = true)
    private SoundInstance mekanism$onPlay(SoundInstance sound) {
        return PlaySoundEvent.filter(sound);
    }
}
