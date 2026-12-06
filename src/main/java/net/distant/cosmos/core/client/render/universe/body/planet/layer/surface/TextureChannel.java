package net.distant.cosmos.core.client.render.universe.body.planet.layer.surface;

import net.distant.cosmos.api.universe.data.object.TextureSlots;
import net.distant.cosmos.api.universe.render.lod.DetailTier;
import net.distant.cosmos.core.client.render.universe.sampler.SamplerMode;
import net.soul.shade.api.sampler.SoulSampler;

public enum TextureChannel {

    ALBEDO("AlbedoMap", DetailTier.MINIMAL),
    NIGHT("NightMap", DetailTier.LOW),
    EMISSIVE("EmissiveMap", DetailTier.MEDIUM),
    SPECULAR("SpecularMap",DetailTier.FULL),
    NORMAL("NormalMap", DetailTier.HIGH),
    FLOW("FlowMap", DetailTier.HIGH);

    static final TextureChannel[] ALL = values();

    private final String uniform;
    private final DetailTier coarsest;

    TextureChannel(String uniform, DetailTier coarsest) {
        this.uniform = uniform;
        this.coarsest = coarsest;
    }

    public String uniform() {
        return uniform;
    }

    public boolean sampledAt(DetailTier tier) {
        return tier.isAtLeastAsFineAs(coarsest);
    }

    public SoulSampler create(TextureSlots slots) {
        return switch (this) {
            case ALBEDO -> slots.hasAlbedo() ? SamplerMode.MIPMAPPED_REPEAT.apply(new SoulSampler(slots.albedo)) : null;
            case NIGHT -> slots.hasNight() ? SamplerMode.MIPMAPPED_REPEAT.apply(new SoulSampler(slots.night)) : null;
            case EMISSIVE -> slots.hasEmissive() ? SamplerMode.MIPMAPPED_REPEAT.apply(new SoulSampler(slots.emissive)) : null;
            case SPECULAR -> slots.hasSpecular() ? SamplerMode.MIPMAPPED_REPEAT.apply(new SoulSampler(slots.specular)) : null;
            case NORMAL -> slots.hasNormal() ? SamplerMode.MIPMAPPED.apply(new SoulSampler(slots.normal)) : null;
            // flow only loads when there is no normal map, normal wins
            case FLOW -> !slots.hasNormal() && slots.hasFlow() ? SamplerMode.MIPMAPPED_REPEAT.apply(new SoulSampler(slots.flow)) : null;
        };
    }
}