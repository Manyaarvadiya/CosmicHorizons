package net.distant.cosmos.core.client.weather.storm;

import net.distant.cosmos.core.registry.CosmosSounds;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.sounds.SoundSource;

// looping wind that eases to its target volume and stops by itself when silent
final class StormWindSound extends AbstractTickableSoundInstance {

    private static final float EASE = 0.08f;
    private static final float SILENT = 0.005f; // volume under which a quiet loop stops

    private float target; // volume it is easing towards

    StormWindSound(float pitch) {
        super(CosmosSounds.STORM_WIND, SoundSource.WEATHER, SoundInstance.createUnseededRandom());
        // relative + no attenuation = plays inside your head, not from a position
        this.looping = true;
        this.delay = 0;
        this.relative = true;
        this.attenuation = SoundInstance.Attenuation.NONE;
        this.volume = 0f;
        this.pitch = pitch;
    }

    void target(float target) {
        this.target = target;
    }

    @Override
    // starts at volume 0, without this the sound engine would just skip it
    public boolean canStartSilent() {
        return true;
    }

    @Override
    // ease toward the target, stop once its meant to be silent and quiet enough
    public void tick() {
        volume += (target - volume) * EASE;
        if (target <= 0f && volume < SILENT) stop();
    }
}