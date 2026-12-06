package net.distant.cosmos.api.universe.registry.post;

// holds the references for the paths of all post effects used
public enum CosmosPostEffect {

    LENS_FLARE("sky/lens_flare"), // only contains the visual data now
    VIGNETTE ("visual/vignette"),
    // the per shape ones are in CosmosPostShader
    SKYBOX("sky/skybox"),
    SKY_ATMOSPHERE("sky/atmosphere");

    private final String resourcePath;
    CosmosPostEffect(String path) {
        this.resourcePath = path;
    }

    public String path() {
        return resourcePath;
    }
}