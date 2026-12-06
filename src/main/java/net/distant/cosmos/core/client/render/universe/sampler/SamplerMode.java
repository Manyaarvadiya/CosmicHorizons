package net.distant.cosmos.core.client.render.universe.sampler;

import net.soul.shade.api.sampler.SoulSampler;
import net.soul.shade.api.sampler.SoulSamplerParameter;

public enum SamplerMode {

    // mag stays nearest on both so the textures stay blocky up close
    MIPMAPPED {
        @Override
        public SoulSampler apply(SoulSampler sampler) {
            sampler.setMinFilter(SoulSamplerParameter.NearestMipmapLinear);
            sampler.setMagFilter(SoulSamplerParameter.Nearest);
            sampler.setGenerateMipmaps(true);
            return sampler;
        }
    },
    MIPMAPPED_REPEAT {
        @Override
        public SoulSampler apply(SoulSampler sampler){
            sampler.setMinFilter(SoulSamplerParameter.NearestMipmapLinear);
            sampler.setMagFilter(SoulSamplerParameter.Nearest);
            sampler.setWrapR(SoulSamplerParameter.Repeat);
            sampler.setWrapS(SoulSamplerParameter.Repeat);
            sampler.setWrapT(SoulSamplerParameter.Repeat);
            sampler.setGenerateMipmaps(true);
            return sampler;
        }
    };

    public abstract SoulSampler apply(SoulSampler sampler);
}
