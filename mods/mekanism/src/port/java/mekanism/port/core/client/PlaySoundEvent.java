package mekanism.port.core.client;

import mekanism.port.neo.common.NeoForge;
import net.minecraft.client.resources.sounds.SoundInstance;

public final class PlaySoundEvent {
    private final SoundInstance original;
    private SoundInstance sound;

    private PlaySoundEvent(SoundInstance original) { this.original = sound = original; }

    public SoundInstance getOriginalSound() { return original; }
    public String getName() { return original.getIdentifier().getPath(); }
    public SoundInstance getSound() { return sound; }
    public void setSound(SoundInstance sound) { this.sound = sound; }

    public static SoundInstance filter(SoundInstance sound) {
        return NeoForge.EVENT_BUS.post(new PlaySoundEvent(sound)).getSound();
    }
}
