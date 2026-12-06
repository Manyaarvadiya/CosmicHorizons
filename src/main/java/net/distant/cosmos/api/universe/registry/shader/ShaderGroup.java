package net.distant.cosmos.api.universe.registry.shader;
// holds the name of all the folders used and which ones have load: false
// gave a Auto mode as well for later
public enum ShaderGroup {
    COMMON("common", ShaderLoadMode.AUTO),
    BOUNDING("bounding", ShaderLoadMode.AUTO),
    SKY("sky", ShaderLoadMode.AUTO),
    WEATHER("weather", ShaderLoadMode.AUTO),
    REENTRY("reentry", ShaderLoadMode.AUTO),
    LIGHT("light", ShaderLoadMode.AUTO),
    SHIP("ship",ShaderLoadMode.AUTO),
    THRUST("ship/thrust", ShaderLoadMode.AUTO),
    SKYBOX("universe/skybox", ShaderLoadMode.AUTO),
    BLACK_HOLE("universe/black_hole", ShaderLoadMode.MANAGED),
    STAR("universe/star", ShaderLoadMode.MANAGED),
    PLANET_SURFACE("universe/planet/surface", ShaderLoadMode.MANAGED),
    PLANET_CLOUD("universe/planet/cloud", ShaderLoadMode.MANAGED),
    PLANET_ATMOSPHERE("universe/planet/atmosphere", ShaderLoadMode.MANAGED),
    PLANET_RING("universe/planet/ring", ShaderLoadMode.MANAGED);


    private final String resourcePath;
    private final ShaderLoadMode loadMode;

    ShaderGroup(String path, ShaderLoadMode loadMode){
        this.resourcePath = path;
        this.loadMode = loadMode;
    }

    public String path() {
        return resourcePath;
    }

    public ShaderLoadMode loadMode() {
        return loadMode;
    }

    public boolean isManaged(){
        return loadMode==ShaderLoadMode.MANAGED;
    }
}