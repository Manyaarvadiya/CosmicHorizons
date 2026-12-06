package net.distant.cosmos.api.universe.render.panorama;

import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;

// the looping sound instance - fades in and out by itself now
class PanoramaMusicTrack extends AbstractTickableSoundInstance {

    final PanoramaMusic music;
    private float fade;
    private boolean fadingOut;

    PanoramaMusicTrack(PanoramaMusic music) {
        super(SoundEvent.createVariableRangeEvent(music.sound), SoundSource.MUSIC, SoundInstance.createUnseededRandom());
        this.music = music;
        this.looping =true;
        this.delay = 0;
        this.relative = true;
        this.attenuation = SoundInstance.Attenuation.NONE;
        this.fade = music.fadeInSeconds <= 0f ? 1f : 0f;
        this.volume=level();
        this.pitch = music.pitch;
    }
    
    void fadeOut(){
        fadingOut = true;
    }

    @Override
    // with a fade in the volume starts at 0, which is why this has to be true
    public boolean canStartSilent(){
        return true;
    }

    @Override
    public void tick() {
        float secs = fadingOut ? music.fadeOutSeconds : music.fadeInSeconds;
        // 20 ticks a second, so one tick is 1/(secs*20) of the fade. no fade time = instant
        float stp = secs <= 0f ? 1f : 1f / (secs * 20f);
        fade = fadingOut ? Math.max(fade - stp, 0f) : Math.min(fade + stp, 1f);
        if (fadingOut && fade <= 0f) {
            stop();
            return;
        }

        volume = level();
        pitch = music.pitch;
    }

    private float level() {
        return Mth.clamp(music.volume, 0f, 1f) * PanoramaEngine.smoother(fade);
    }

}