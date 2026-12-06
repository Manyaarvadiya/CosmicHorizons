package net.distant.cosmos.core.client.render.universe.skybox;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.AbstractTexture;
import net.minecraft.resources.ResourceLocation;
import net.soul.shade.api.sampler.SoulSampler;

import java.util.HashMap;
import java.util.Map;
final class SkyboxTextures {

    private final Map<String, SoulSampler> samplers = new HashMap<>();

    // sampler per path, cached. null if the path or the texture isnt there
    SoulSampler get(String path) {
        if(path == null) return null;
        SoulSampler cached = samplers.get(path);
        if (cached != null) return cached;
        ResourceLocation location = ResourceLocation.tryParse(path);
        if(location == null) return null;
        AbstractTexture tex = Minecraft.getInstance().getTextureManager().getTexture(location);
        if (tex == null) return null;
        SoulSampler sampler = new SoulSampler(tex.getId());
        samplers.put(path,sampler);
        return sampler;
    }

    void clear() {
        samplers.clear();
    }
}
