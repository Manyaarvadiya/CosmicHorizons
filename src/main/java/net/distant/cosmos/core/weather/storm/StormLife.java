package net.distant.cosmos.core.weather.storm;

import net.distant.cosmos.core.weather.WeatherMath;
import net.distant.cosmos.core.physics.Easing;
import net.minecraft.util.Mth;

// timings of a storm - how it comes down, stays and leaves, per funnel
public final class StormLife {

    public static final int APPEAR = 960;
    public static final int LEAVE = 400;
    public static final int MAX_DELAY = 700;
    public static final int MAX_EARLY = 600;
    public static final float TOUCHDOWN = 0.995f;
    public static final float STUB = 0.16f; // reach it starts with before coming down

    private StormLife() {}

    // reach is how far down the funnel is, thin is the body thickness, fade is the overall strength
    public record State(float reach, float thin, float fade) {

        public boolean grounded() {
            return reach >= TOUCHDOWN;
        }
        public float gap(float height) {
            return (1f - reach) * height;
        }
    }

    public static State at(float currentTick, long startTick, long endTick, int stormEntityId, int funnelIndex, int funnelTotal) {
        float delay = funnelTotal == 1 ? 0f : unit(stormEntityId, funnelIndex, 1) * MAX_DELAY;
        float early = funnelTotal == 1 ? 0f : unit(stormEntityId, funnelIndex, 2) * MAX_EARLY;

        float rise  = Mth.clamp((currentTick - startTick - delay) / APPEAR, 0f, 1f);
        float fall = Mth.clamp((endTick - currentTick - early) / LEAVE, 0f, 1f);

        float reach = Math.min(STUB + (1f - STUB) * Easing.smootherrrstep(rise), Easing.smootherrrstep(fall));
        float body = Math.min(smooth(rise / 0.9f) * 0.7f + 0.3f, smooth(fall / 0.6f) * 0.7f+0.3f);
        float fade = smooth(rise * 8f) * smooth(fall * 3f);
        return new State(reach, body, fade);
    }


    // stable random from 0 to 1 for the same id, index and salt
    public static float unit(int stormEntityId, int funnelIndex, int salt){
        // bit mixing constants of an integer hash
        int hash = stormEntityId * 73856093 ^ funnelIndex * 19349663 ^ salt * 83492791;
        hash ^= hash >>> 15;
        hash *= 0x2c1b3c6d;
        hash ^= hash >>> 12;
        hash *= 0x297a2d39;
        hash ^= hash >>> 15;
        return (hash & 0xFFFFFF) / (float) 0x1000000;
    }

    public static float smooth(float xValue) {
        return WeatherMath.smoothstep(xValue);
    }
}
