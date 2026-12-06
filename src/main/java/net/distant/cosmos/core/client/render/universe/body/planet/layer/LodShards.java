package net.distant.cosmos.core.client.render.universe.body.planet.layer;

import net.distant.cosmos.api.universe.data.Defaults;
import net.distant.cosmos.api.universe.data.Model;
import net.distant.cosmos.api.universe.render.lod.CosmosLOD;
import net.distant.cosmos.api.universe.render.lod.DetailTier;
import net.minecraft.resources.ResourceLocation;

import java.util.Arrays;

public final class LodShards {

    // one resolved shard per detail tier, thrown away when the model points at a diffrent shard path
    private final ResourceLocation[] tiers = new ResourceLocation[DetailTier.values().length];

    private ResourceLocation baseShard;
    private String basePath;

    public ResourceLocation resolve(Model model, String namespace, DetailTier tier) {
        String path = model.shard(namespace);
        if(path == null) path = Defaults.MODEL_SHARD;
        if(baseShard == null || !path.equals(basePath)){
            baseShard = new ResourceLocation(path);
            basePath=path;
            Arrays.fill(tiers, null);
        }

        ResourceLocation shardLocation = tiers[tier.ordinal()];
        if (shardLocation == null) {
            shardLocation = CosmosLOD.shard(baseShard, tier.level());
            tiers[tier.ordinal()] = shardLocation;
        }
        return shardLocation;
    }
}