package net.distant.cosmos.api.universe.render.lod;

import net.minecraft.resources.ResourceLocation;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
public final class CosmosLOD {

    private static final List<CosmosLODHook> hooks=new CopyOnWriteArrayList<>();

    private CosmosLOD(){}

    public static void register(CosmosLODHook hook) {
        if (!hooks.contains(hook)) hooks.add(hook);
    }

    public static void unregister(CosmosLODHook hook) {
        hooks.remove(hook);
    }

    // lets other mods swap the shard for a lower detail one - level 1 allways stays the base
    public static ResourceLocation shard(ResourceLocation base, int detailLevel) {
        if(detailLevel <= 1) return base;
        for (int i=0; i < hooks.size(); i++){
            ResourceLocation variant = hooks.get(i).shardForLod(base, detailLevel);
            if (variant != null) return variant;
        }
        return base;
    }
}
