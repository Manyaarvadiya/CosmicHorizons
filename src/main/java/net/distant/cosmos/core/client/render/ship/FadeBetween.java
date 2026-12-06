package net.distant.cosmos.core.client.render.ship;

import net.minecraft.util.Mth;

final class FadeBetween {

    private FadeBetween() {
    }

    // smoothstep written out, edgeStart can be bigger than edgeEnd and then it falls instead of rising
    static float smooth(float edgeStart, float edgeEnd, float sample) {
        float blend = Mth.clamp((sample - edgeStart) / (edgeEnd - edgeStart), 0.0F, 1.0F);
        // same as smoothstep(0,1,x) written out
        return blend*blend * (3.0F - 2.0F * blend);
    }
}
