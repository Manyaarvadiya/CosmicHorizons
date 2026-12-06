package net.distant.cosmos.core.client.render.universe.sky;

import net.minecraft.util.Mth;

// everything regarding the planet to space fade altitude is now here ( only for planet with atmosphere )
public final class SkyAltitude {

    // the START / END pairs are fractions of the escape radius where each ramp begins and ends
    private static final float ATMOSPHERE_START = 0.1F;
    private static final float ATMOSPHERE_END = 0.85F;
    private static final double ATMOSPHERE_TAIL = 0.7D;
    private static final float SPACE_START= 0.6F;
    private static final float SPACE_END = 0.95F;
    private static final float FRAME_START = 0.25F;
    private static final float FRAME_END = 0.9F;

    private SkyAltitude() {
    }

    public static float atmosphere(double height, float escapeRadius) {
        float thinning = 1.0F - ramp(height, escapeRadius, ATMOSPHERE_START, ATMOSPHERE_END);
        // pow below 1 keeps the atmosphere a bit stronger in the mid heights
        return (float) Math.pow(thinning, ATMOSPHERE_TAIL);
    }

    public static float space(double height,float escapeRadius){
        return ramp(height, escapeRadius, SPACE_START, SPACE_END);
    }

    // plain 0..1 fraction of the escape radius
    public static float height(double height, float escapeRadius) {
        return escapeRadius <= 0.0F ? 0.0F : Mth.clamp((float) (height / escapeRadius), 0.0F, 1.0F);
    }

    public static float frame(double height, float escapeRadius) {
        return ramp(height, escapeRadius, FRAME_START, FRAME_END);
    }
    private static float ramp(double height, float escapeRadius, float from, float to) {
        if(escapeRadius <= 0.0F) return 0.0F;

        float edgeT= Mth.clamp((float) ((height / escapeRadius - from) / (to - from)), 0.0F, 1.0F);
        // smoothstep works ig
        return edgeT * edgeT * (3.0F - 2.0F * edgeT);
    }
}