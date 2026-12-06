package net.distant.cosmos.api.universe.registry;

import net.distant.cosmos.CosmosMod;
import net.soul.shade.api.shard.Shard;
import net.soul.shade.api.storage.shard.ShardBufferStorage;

// holds the references for the model shards
public enum CosmosShape {

    SKYBOX("shape/skybox"),
    INVERTED_CUBE("shape/inverted_cube"),
    PARTICLE("shape/particle"),
    RING("shape/ring"),
    FLARE("visual/flare"),
    TWISTER("weather/twister"),
    TORNADO("weather/tornado"),
    SHIP("ship/t1"),// will add more later
    BOUNDING_BOX("bounding/box"),
    BOUNDING_SPHERE("bounding/sphere");

    private final String resourcePath;

    CosmosShape(String path){
        this.resourcePath = path;
    }

    public String path() {
        return resourcePath;
    }
    public void bind(Shard shard){
        bind(shard, CosmosMod.MODID);
    }

    // namespace is for the addons which have thier own shapes
    public void bind(Shard shard, String namespace) {
        shard.setBuffer(ShardBufferStorage.get(namespace, resourcePath));
    }
}