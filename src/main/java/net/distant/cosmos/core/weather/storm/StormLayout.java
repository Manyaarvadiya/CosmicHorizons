package net.distant.cosmos.core.weather.storm;

import static net.distant.cosmos.core.weather.WeatherMath.TAU;
import net.minecraft.world.phys.Vec3;

// where each funnel sits around the storm center when there is more than one
public final class StormLayout {


    // orbit of the funnels around the storm center. radius breathes in and out (BREATH), the
    // angle drifts (ANGLE_RATE) and SWAY/JITTER stop it looking like a clock hand. *_RATE are
    // per tick
    private static final double MIN_RADIUS = 70.0;
    private static final double MAX_RADIUS = 110.0; // farthest a funnel orbits the center
    private static final double BREATH = 0.12;
    private static final double ANGLE_RATE = 0.0012;
    private static final double BREATH_RATE = 0.0021;
    private static final double SWAY = 0.15; // wobble added to the angle
    private static final double SWAY_RATE = 0.0043;
    private static final double JITTER = 0.25;

    private StormLayout() {}

    public static Vec3 offset(int funnelTotal, int funnelIndex, float stormAgeTicks, int stormEntityId) {
        if(funnelTotal == 1) return Vec3.ZERO;

        double baseRadius = MIN_RADIUS + (MAX_RADIUS - MIN_RADIUS) * StormLife.unit(stormEntityId, funnelIndex, 3);
        double directionValue = StormLife.unit(stormEntityId, 0, 4) < 0.5 ? -1.0 : 1.0;
        // every value gets its own salt so none of them line up, the numbers are just random
        double phase = StormLife.unit(stormEntityId, 0, 6) * TAU + TAU * funnelIndex / funnelTotal + (StormLife.unit(stormEntityId, funnelIndex, 13) - 0.5) * JITTER * TAU / funnelTotal;
        double breathPhase = StormLife.unit(stormEntityId, funnelIndex, 7) * TAU;
        double swayPhase = StormLife.unit(stormEntityId, funnelIndex, 8) * TAU;
        double breathRate = BREATH_RATE * (0.5 + StormLife.unit(stormEntityId, funnelIndex, 9));

        double angle = phase + directionValue * ANGLE_RATE * stormAgeTicks + Math.sin(stormAgeTicks * SWAY_RATE + swayPhase) * SWAY;
        double radius = baseRadius * (1.0 + Math.sin(stormAgeTicks * breathRate + breathPhase) * BREATH);
        return new Vec3(Math.cos(angle) * radius, 0.0, Math.sin(angle) * radius);
    }
}
