package net.distant.cosmos.api.universe.render.panorama;

import net.minecraft.resources.ResourceLocation;

// setters return this so you can chain them like in CosmosPanorama
public class PanoramaMusic {

    private static final float DEFAULT_VOLUME = 1f;
    private static final float DEFAULT_PITCH = 1f;
    private static final float DEFAULT_FADE_IN = 4f;
    private static final float DEFAULT_FADE_OUT = 3f;
    private static final float DEFAULT_GAP = 1f;

    public final ResourceLocation sound;
    public float volume = DEFAULT_VOLUME;
    public float pitch = DEFAULT_PITCH;

    public float fadeInSeconds = DEFAULT_FADE_IN;
    public float fadeOutSeconds = DEFAULT_FADE_OUT;

    public float gapSeconds = DEFAULT_GAP; // pause after the fade out before the next music starts
    public boolean silenceVanilla = true; // stops the vanilla menu music while this plays

    public PanoramaMusic(ResourceLocation sound) {
        if(sound == null) throw new IllegalArgumentException("panorama music needs a sound");
        this.sound = sound;
    }

    // string version just builds the ResourceLocation
    public PanoramaMusic(String sound) {
        this(new ResourceLocation(sound));
    }

    public PanoramaMusic volume(float newVolume){
        this.volume =newVolume;
        return this;
    }

    public PanoramaMusic pitch(float newPitch) {
        this.pitch = newPitch;
        return this;
    }

    public PanoramaMusic fade(float inSeconds, float outSeconds) {
        this.fadeInSeconds = inSeconds;
        this.fadeOutSeconds= outSeconds;
        return this;
    }

    public PanoramaMusic fade(float inSeconds, float outSeconds, float gapSeconds){
        return fade(inSeconds, outSeconds).gap(gapSeconds);
    }

    public PanoramaMusic gap(float secs) {
        this.gapSeconds = secs;
        return this;
    }

    public PanoramaMusic silenceVanilla(boolean on){
        this.silenceVanilla = on;
        return this;
    }
}