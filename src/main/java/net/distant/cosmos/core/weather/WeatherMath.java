package net.distant.cosmos.core.weather;

import net.minecraft.util.Mth;

// the maths storms, aurora and meteors all kept pasting around
public final class WeatherMath {

    // full turn in radians, every file had its own copy of this
    public static final double TAU = Math.PI * 2.0;
    public static final float TAU_F = (float) TAU;

    private WeatherMath() {}

    // cubic ease, input gets clamped to 0..1 first
    public static float smoothstep(float fraction) {
        float clampedFraction = Mth.clamp(fraction, 0f, 1f);
        return clampedFraction * clampedFraction * (3f - 2f * clampedFraction);
    }

    // flat distance on the ground plane, height does not count
    public static double horizontalDistance(double deltaX, double deltaZ) {
        return Math.sqrt(deltaX * deltaX + deltaZ * deltaZ);
    }

    public static double saturate(double unclamped) {
        return Mth.clamp(unclamped, 0.0, 1.0);
    }
}
