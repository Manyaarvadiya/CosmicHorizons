package net.distant.cosmos.api.universe.render.lod;

import net.minecraft.resources.ResourceLocation;

public interface CosmosLODHook {
    // return null to keep the base shard
    ResourceLocation shardForLod(ResourceLocation baseShard, int lod);
}
