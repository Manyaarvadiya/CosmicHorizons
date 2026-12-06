package net.distant.cosmos.api.universe.light.shading;

import net.distant.cosmos.api.universe.light.LightSettings;

public final class FaceShading {

    private FaceShading(){
    }

    public static float dot(BlockFace face, float lightDirectionX, float lightDirectionY, float lightDirectionZ){
        return face.stepX*lightDirectionX + face.stepY * lightDirectionY + face.stepZ * lightDirectionZ;
    }

    // 0 when facing away, ramps up to 1 over terminatorWidth so the day/night edge isnt a hard cut
    public static float terminator(float dotProduct){
        if(dotProduct <= 0.0F) return 0.0F;
        return Math.min(1.0F, dotProduct / Math.max(LightSettings.terminatorWidth, 1.0E-4F));
    }

    public static float sunFactor(BlockFace face, float lightDirectionX, float lightDirectionY, float lightDirectionZ) {
        return terminator(dot(face, lightDirectionX, lightDirectionY, lightDirectionZ));
    }

    // lit side goes sunLitMinShade -> 1, dark side goes 1 -> unlitMinShade (dot is negative there)
    public static float angleShade(float dotProduct) {
        if(dotProduct > 0.0F) return LightSettings.sunLitMinShade + (1.0F - LightSettings.sunLitMinShade) * dotProduct;
        return 1.0F + (1.0F - LightSettings.unlitMinShade) * dotProduct;
    }
    // faceContrast 0 = every face same, 1 = full vanilla difference
    public static float directionTint(float vanillaShade) {
        return 1.0F - LightSettings.faceContrast * (1.0F - vanillaShade);
    }

    public static float blockShade(BlockFace face, float lightDirectionX, float lightDirectionY, float lightDirectionZ) {
        return angleShade(dot(face, lightDirectionX, lightDirectionY, lightDirectionZ)) * directionTint(face.vanillaShade);
    }
}
