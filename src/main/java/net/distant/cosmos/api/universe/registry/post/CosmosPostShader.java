package net.distant.cosmos.api.universe.registry.post;

// holds references to all post shader paths and names
// this int used anymore as much
// ok ill keep it for some useage later
public enum CosmosPostShader {

    SHADOW_COMPOSITE("visual/shadow/composite"),
    VIGNETTE( "visual/vignette"),

    LENS_FLARE_COMPOSITE("sky/lens_flare/composite"),
    LENS_FLARE_STAR_COLOR ("sky/lens_flare/star_color"),
    LENS_FLARE_STAR_POSITION("sky/lens_flare/star_position"),

    // one per skybox shape, the bake times are in the Skybox class
    SKYBOX_CLASSIC( "sky/skybox/classic"),
    SKYBOX_TWISTED("sky/skybox/twisted"),
    SKYBOX_QUASAR("sky/skybox/quasar"),

    FOG_AMBIENT("sky/fog/ambient"),
    FOG_TERRAIN ("sky/fog/terrain"),

    // lut stuff i read about in some atmosphere paper, dont remember which
    SKY_LUT("sky/lut"),
    SKY_ATMOSPHERE("sky/atmosphere"),
    DH_BLOOM_MASK("sky/compat/dh_bloom_mask"),
    DH_ALTITUDE_BLEND("sky/compat/dh_altitude_blend");


    private final String resourcePath;
    CosmosPostShader(String path) {
        this.resourcePath = path;
    }

    public String path() {
        return resourcePath;
    }
}