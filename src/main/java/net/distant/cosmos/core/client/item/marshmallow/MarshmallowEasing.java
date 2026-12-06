package net.distant.cosmos.core.client.item.marshmallow;

import net.minecraft.util.Mth;

// todo : put all easings in one single place including one from renderer
final class MarshmallowEasing {

    private MarshmallowEasing() {}

    static float progress(float time, float start, float end) {
        return Mth.clamp(Mth.inverseLerp(time, start, end), 0f, 1f);
    }

    static float easeInOutSine(float tickProgress) {
        return (1f - Mth.cos(tickProgress * Mth.PI)) * 0.5f;
    }
}
