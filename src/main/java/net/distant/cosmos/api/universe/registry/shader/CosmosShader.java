package net.distant.cosmos.api.universe.registry.shader;

import java.util.Arrays;
import java.util.List;
import java.util.Locale;

// hold references to every shader the mod uses - the group is the folder and the string is the file name
public enum CosmosShader {

    DEFAULT(ShaderGroup.COMMON, "default"),

    BOUNDING_WIREFRAME(ShaderGroup.BOUNDING, "wireframe"),


    LENS_FLARE(ShaderGroup.SKY, "lens_flare"),

    AURORA(ShaderGroup.WEATHER, "aurora"),

    STORM(ShaderGroup.WEATHER, "storm"),

    REENTRY_FLAME(ShaderGroup.REENTRY, "flame"),
    REENTRY_SHOCK(ShaderGroup.REENTRY, "shock"),
    // envelope is the flame pass drawn from the same ship mesh, the soft shock at the nose is part of it
    REENTRY_SHIP_ENVELOPE(ShaderGroup.REENTRY, "ship_envelope"),

    LIGHT_BALL(ShaderGroup.LIGHT, "ball"),
    LIGHT_BASIC(ShaderGroup.LIGHT, "basic"),

    SHIP_BASE(ShaderGroup.SHIP, "base"),

    THRUST_ION(ShaderGroup.THRUST, "ion"),
    THRUST_FRONTIER(ShaderGroup.THRUST, "frontier"),
    THRUST_RAPTOR(ShaderGroup.THRUST, "raptor"),
    THRUST_HAWK(ShaderGroup.THRUST,"hawk"),

    SKYBOX(ShaderGroup.SKYBOX, "skybox"),
    SKYBOX_METEOR_SHOWER(ShaderGroup.SKYBOX, "meteor_shower"),

    BLACK_HOLE_COMPOSITE(ShaderGroup.BLACK_HOLE, "composite"),
    BLACK_HOLE_PRESET(ShaderGroup.BLACK_HOLE, "preset"),
    BLACK_HOLE_TEMPERATURE(ShaderGroup.BLACK_HOLE, "temperature"),
    BLACK_HOLE_WARP(ShaderGroup.BLACK_HOLE, "warp"),

    STAR_PRESET(ShaderGroup.STAR, "preset"),
    // the lod ones are the cheeper versions for far away stuff
    STAR_PRESET_LOD3(ShaderGroup.STAR, "lod/preset_lod3"),
    STAR_PRESET_LOD5(ShaderGroup.STAR, "lod/preset_lod5"),
    STAR_TEMPERATURE(ShaderGroup.STAR, "temperature"),
    STAR_TEMPERATURE_LOD3(ShaderGroup.STAR, "lod/temperature_lod3"),
    STAR_TEMPERATURE_LOD5(ShaderGroup.STAR, "lod/temperature_lod5"),

    PLANET_STANDARD(ShaderGroup.PLANET_SURFACE, "standard"),
    PLANET_NORMAL(ShaderGroup.PLANET_SURFACE, "normal"),
    PLANET_GAS(ShaderGroup.PLANET_SURFACE, "gas"),
    PLANET_STANDARD_LOD2(ShaderGroup.PLANET_SURFACE, "lod/standard_lod2"),
    PLANET_NORMAL_LOD2(ShaderGroup.PLANET_SURFACE, "lod/normal_lod2"),
    PLANET_GAS_LOD2(ShaderGroup.PLANET_SURFACE, "lod/gas_lod2"),
    PLANET_LOD3(ShaderGroup.PLANET_SURFACE, "lod/lod3"),
    PLANET_LOD4(ShaderGroup.PLANET_SURFACE, "lod/lod4"),
    PLANET_LOD5(ShaderGroup.PLANET_SURFACE, "lod/lod5"),

    PLANET_CLOUD(ShaderGroup.PLANET_CLOUD, "cloud"),
    PLANET_CLOUD_BAKED(ShaderGroup.PLANET_CLOUD, "cloud_baked"),
    PLANET_CLOUD_LOD3(ShaderGroup.PLANET_CLOUD, "lod/cloud_lod3"),
    PLANET_CLOUD_LOD5(ShaderGroup.PLANET_CLOUD, "lod/cloud_lod5"),

    PLANET_ATMOSPHERE(ShaderGroup.PLANET_ATMOSPHERE, "atmosphere"),
    PLANET_ATMOSPHERE_LOD3(ShaderGroup.PLANET_ATMOSPHERE, "lod/atmosphere_lod3"),
    PLANET_ATMOSPHERE_LOD5(ShaderGroup.PLANET_ATMOSPHERE, "lod/atmosphere_lod5"),

    // moved ths inside planet folder now
    RING_FLAT(ShaderGroup.PLANET_RING, "flat"),
    RING_PARTICLE(ShaderGroup.PLANET_RING, "particle");

    private final ShaderGroup group;
    private final String file;

    CosmosShader(ShaderGroup group, String file) {
        this.group = group;
        this.file = file;
    }

    public ShaderGroup group(){
        return group;
    }

    public String path() {
        return group.path()+"/"+file;
    }

    public String key() {
        return name().toLowerCase(Locale.ROOT);
    }

    public boolean isManaged() {
        return group.isManaged();
    }

    // only the managed groups
    public static List<CosmosShader> managed(){
        return Arrays.stream(values()).filter(CosmosShader::isManaged).toList();
    }

    public static List<CosmosShader> inGroup(ShaderGroup group) {
        return Arrays.stream(values()).filter(shader -> shader.group == group).toList();
    }
}