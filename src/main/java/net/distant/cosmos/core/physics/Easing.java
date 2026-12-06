package net.distant.cosmos.core.physics;

import net.minecraft.util.Mth;

public final class Easing {

    private Easing() {}

    // cubic ease out
    public static float easeOut(float progress){
        float inverse = 1f - Mth.clamp(progress,0f, 1f);
        return 1f - inverse * inverse * inverse;
    }

    public static float smootherrrstep(float progress) {
        float clampedProgress = Mth.clamp(progress,0f, 1f);
        return clampedProgress * clampedProgress * clampedProgress * (clampedProgress * (clampedProgress * 6f - 15f) + 10f);
    }
}