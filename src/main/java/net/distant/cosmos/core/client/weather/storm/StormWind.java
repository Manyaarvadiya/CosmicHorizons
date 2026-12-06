package net.distant.cosmos.core.client.weather.storm;

import net.distant.cosmos.core.entity.weather.storm.StormEntity;
import net.distant.cosmos.core.weather.storm.StormLife;
import net.distant.cosmos.core.weather.storm.StormType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.sounds.SoundManager;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

@Mod.EventBusSubscriber(Dist.CLIENT)
// the wind loop - volume and pitch follow the closest funnel
public final class StormWind {

    // how far you can hear the wind grows with the funnel width. NEAR_* is the steep boost when
    // you are right next to it, PITCH_* is which way the loop sounds, wider = deeper
    private static final double RANGE_PER_WIDTH = 7.0;
    private static final float AUDIBLE = 0.01f; // loudness needed to start the loop
    private static final float NEAR_BOOST = 0.6f;
    private static final int NEAR_POWER = 6;
    private static final float REACH_FLOOR = 0.5f;
    private static final float PITCH_BASE = 1.3f; // pitch before the width is taken into account
    private static final float PITCH_PER_WIDTH = 0.02f;
    private static final float PITCH_MIN = 0.7f;
    private static final float PITCH_MAX = 1.2f;

    private static final Map<Integer, StormWindSound> LOOPS = new HashMap<>();

    private StormWind() {}

    @SubscribeEvent
    // runs at the end of the tick so entity positions are up to date
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;

        Minecraft client = Minecraft.getInstance();
        ClientLevel clientLevel = client.level;
        LocalPlayer player = client.player;
        if (clientLevel == null || player == null) {
            stopAll();
            return;
        }
        // paused: leave the loops alone so they keep their volume
        if (client.isPaused()) return;

        float gameTimeWithPartial = clientLevel.getGameTime();
        Set<Integer> heard = new HashSet<>();

        for (StormEntity storm : StormVisual.active(clientLevel)) {
            float loudness = loudness(storm, player.position(), gameTimeWithPartial);
            StormWindSound loop = LOOPS.get(storm.getId());

            // loops are only created once its audible, and they remove themselves when silent
            if (loop == null || loop.isStopped()){
                if (loudness < AUDIBLE) continue;
                loop = new StormWindSound(pitch(storm.type()));
                LOOPS.put(storm.getId(), loop);
                client.getSoundManager().play(loop);
            }

            loop.target(loudness);
            heard.add(storm.getId());
        }
        LOOPS.entrySet().removeIf(entry -> {
            if (!heard.contains(entry.getKey())) entry.getValue().target(0f);
            return entry.getValue().isStopped();
        });
    }

    // loudest funnel wins. closeness squared plus a steep close boost so it ramps in slowly and gets loud next to it
    // funnels that are still coming down are quieter (REACH_FLOOR)
    private static float loudness(StormEntity storm, Vec3 listener, float gameTimeWithPartial) {
        double range = storm.type().width() * RANGE_PER_WIDTH;
        float loudest = 0f;

        for (int i = 0; i < storm.funnelCount(); i++) {
            StormLife.State funnelLifeState = storm.funnelState(i, gameTimeWithPartial);
            double distance = storm.funnelBase(i, 0f).distanceTo(listener);
            float closeness = (float) Mth.clamp(1.0 - distance / range, 0.0, 1.0);
            float funnelLevel = Math.min(1f, closeness * closeness+NEAR_BOOST * (float) Math.pow(closeness, NEAR_POWER));
            float presence=funnelLifeState.fade()*(REACH_FLOOR+(1f-REACH_FLOOR) * funnelLifeState.reach());
            loudest = Math.max(loudest, funnelLevel*presence);
        }
        return loudest;
    }

    private static float pitch(StormType type) {
        return Mth.clamp(PITCH_BASE - type.width() * PITCH_PER_WIDTH, PITCH_MIN, PITCH_MAX);
    }

    private static void stopAll() {
        if (LOOPS.isEmpty()) return;
        SoundManager sounds = Minecraft.getInstance().getSoundManager();
        for (StormWindSound loop : LOOPS.values()) sounds.stop(loop);
        LOOPS.clear();
    }
}