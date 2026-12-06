package net.distant.cosmos.api.universe.render.panorama;

import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.sounds.SoundSource;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.sound.PlaySoundEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.ArrayList;
import java.util.List;

@Mod.EventBusSubscriber(modid = "cosmos", bus = Mod.EventBusSubscriber.Bus.FORGE,value = {Dist.CLIENT})
public class PanoramaMusicPlayer {

    private static final List<PanoramaMusicTrack> fading= new ArrayList<>(); // old tracks that are still fading out

    private static PanoramaMusicTrack current;
    private static int wait; // ticks to wait before starting the next track
    private static boolean silencing; // goes back to false once nothing of ours is playing or fading

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event){
        if(event.phase != TickEvent.Phase.END) return;

        PanoramaMusic want = wanted();
        if(current != null && current.music != want) release();
        fading.removeIf(PanoramaMusicTrack::isStopped);

        // still waiting out the fade out + gap of the last track
        if (wait > 0) {
            wait--;
            return;
        }

        if(current == null && want != null) start(want);
        else if (current == null && fading.isEmpty()) {
            silencing = false;
        }
    }

    @SubscribeEvent
    // cancels the vanilla music while ours is playing or about to start
    public static void onPlaySound(PlaySoundEvent event) {
        SoundInstance snd = event.getSound();
        if(snd == null || !silencing) return;
        if(snd instanceof PanoramaMusicTrack) return;
        if (snd.getSource() != SoundSource.MUSIC) return;
        if (current == null && fading.isEmpty() && wait <= 0) return;
        // null here makes forge skip the sound, got that from the PlaySoundEvent source
        event.setSound(null);
    }

    public static boolean isPlaying() {
        return current != null;
    }

    private static void start(PanoramaMusic music) {
        Minecraft minecraft = Minecraft.getInstance();
        silencing = music.silenceVanilla;
        if (silencing) minecraft.getMusicManager().stopPlaying();
        current = new PanoramaMusicTrack(music);
        minecraft.getSoundManager().play(current);
    }

    private static void release() {
        PanoramaMusic finishedMusic = current.music;
        current.fadeOut();
        fading.add(current);
        // next track waits until this one is faded out + the gap
        wait= Math.max(wait, ticks(finishedMusic.fadeOutSeconds+finishedMusic.gapSeconds));
        current = null;
    }

    private static int ticks(float seconds) {
        return Math.max(0, Math.round(seconds * 20f));
    }

    // null when there should be no music - in a world, no screen, loading or the vanilla panorama
    private static PanoramaMusic wanted() {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level != null || minecraft.screen == null || minecraft.getOverlay() != null) return null;
        if (PanoramaEngine.isShowingVanilla()) return null;
        Panorama panorama = PanoramaEngine.active();
        return panorama == null ? null : panorama.music;
    }
}