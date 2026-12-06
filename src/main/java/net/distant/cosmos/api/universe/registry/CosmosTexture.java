package net.distant.cosmos.api.universe.registry;

import net.soul.shade.api.sampler.SoulSampler;


// just stores all the texture references, like the mian ones
// update -  the steelball, grenade, blast charge are now referenced from items folder directly
public enum CosmosTexture {

    TEMPERATURE("cosmos:textures/universe/misc/temperature.png"),
    WAVELENGTH("cosmos:textures/universe/misc/wavelength.png"), // had past use but lets keep it for later
    NOISE("cosmos:textures/universe/misc/noise.png"),
    METEOR_ATLAS("cosmos:textures/universe/misc/meteor_atlas.png"),
    FLARE_ATLAS("cosmos:textures/universe/misc/flare_atlas.png"),
    PARTICLE("cosmos:textures/universe/misc/particle.png"); // used in the editor later
    private final String location;

    CosmosTexture(String location) {
        this.location = location;
    }

    public String location() {
        return location;
    }

    // ready to put in a sampler map
    public SoulSampler sampler() {
        return new SoulSampler(location);
    }
}