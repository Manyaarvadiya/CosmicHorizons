package net.distant.cosmos.api.universe.registry.shader;

import net.distant.cosmos.api.universe.data.object.BlackHole;
import net.distant.cosmos.api.universe.data.object.Star;
import net.distant.cosmos.api.universe.data.object.TextureSlots;
import net.distant.cosmos.api.universe.data.sky.Skybox;
import net.distant.cosmos.api.universe.registry.post.CosmosPostShader;
import net.distant.cosmos.api.universe.render.lod.DetailTier;

// picks the shader from the detail tier and what the body has
public final class ShaderSelector {

    private ShaderSelector() {
    }

    public static CosmosShader star(Star.ColorMode colorMode, DetailTier tier){
        boolean useTemperature = colorMode == Star.ColorMode.TEMP;
        return switch(tier){
            case MINIMAL -> useTemperature ? CosmosShader.STAR_TEMPERATURE_LOD5 : CosmosShader.STAR_PRESET_LOD5;
            case MEDIUM, LOW -> useTemperature ? CosmosShader.STAR_TEMPERATURE_LOD3 : CosmosShader.STAR_PRESET_LOD3;
            case FULL, HIGH -> useTemperature ? CosmosShader.STAR_TEMPERATURE : CosmosShader.STAR_PRESET;
        };
    }


    public static CosmosShader blackHole(BlackHole.ColorMode colorMode){
        return switch (colorMode){
            case WARP -> CosmosShader.BLACK_HOLE_WARP;
            case TEMP -> CosmosShader.BLACK_HOLE_TEMPERATURE;
            case PRE -> CosmosShader.BLACK_HOLE_PRESET;
        };
    }
    // full and high look for a normal map or flow, the rest dont care
    public static CosmosShader planetSurface(DetailTier tier, TextureSlots slots) {
        return switch (tier) {
            case FULL -> slots.hasNormal() ? CosmosShader.PLANET_NORMAL : slots.hasFlow() ? CosmosShader.PLANET_GAS : CosmosShader.PLANET_STANDARD;
            case HIGH -> slots.hasNormal() ? CosmosShader.PLANET_NORMAL_LOD2 : slots.hasFlow() ? CosmosShader.PLANET_GAS_LOD2 : CosmosShader.PLANET_STANDARD_LOD2;
            case MEDIUM -> CosmosShader.PLANET_LOD3;
            case LOW -> CosmosShader.PLANET_LOD4;
            case MINIMAL -> CosmosShader.PLANET_LOD5;
        };
    }
    public static CosmosShader cloud(DetailTier tier){
        return switch (tier){
            case MINIMAL -> CosmosShader.PLANET_CLOUD_LOD5;
            case MEDIUM, LOW -> CosmosShader.PLANET_CLOUD_LOD3;
            case FULL, HIGH -> CosmosShader.PLANET_CLOUD;
        };
    }

    public static CosmosShader atmosphere(DetailTier tier) {
        return switch(tier) {
            case MINIMAL -> CosmosShader.PLANET_ATMOSPHERE_LOD5;
            case MEDIUM, LOW -> CosmosShader.PLANET_ATMOSPHERE_LOD3;
            case FULL, HIGH -> CosmosShader.PLANET_ATMOSPHERE;
        };
    }

    // no shape means classic
    public static CosmosPostShader skyboxBake(Skybox.Shape shape) {
        if(shape == null) return CosmosPostShader.SKYBOX_CLASSIC;
        return switch (shape){
            case TWISTED -> CosmosPostShader.SKYBOX_TWISTED;
            case QUASAR -> CosmosPostShader.SKYBOX_QUASAR;
            case CLASSIC -> CosmosPostShader.SKYBOX_CLASSIC;
        };
    }
}