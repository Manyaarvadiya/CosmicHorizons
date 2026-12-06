package net.distant.cosmos.api.universe.light.shading;

public final class SkyLightPacking {

    // block 15 + sky 15 in vanilla packed form
    public static final int FULL_BRIGHT = 15728880;

    private SkyLightPacking(){
    }

    // sky goes in bits20+, keeps only the low byte of the old light (block light)
    public static int withSky(int packedLight, float skyLevel){
        float clamped = skyLevel < 0.0F ? 0.0F : Math.min(skyLevel, 15.0F);
        return (Math.round(clamped) << 20) | (packedLight & 0xFF);
    }
}