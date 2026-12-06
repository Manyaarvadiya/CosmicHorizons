package net.distant.cosmos.core.registry;

import net.distant.cosmos.CosmosMod;
import net.distant.cosmos.api.universe.registry.shader.CosmosShader;
import net.distant.cosmos.api.universe.registry.shader.CosmosShaderManager;
import net.distant.cosmos.api.universe.registry.shader.CosmosShaderRegistry;

public class CosmosShaders {

    public static final String THRUST_RING = "ship/thrust/ring";

    public static void registerAll() {
        for (CosmosShader shader : CosmosShader.managed()) {
            CosmosShaderRegistry.loadSingle(CosmosMod.MODID, shader.path());
            CosmosShaderManager.register(shader);
        }

        CosmosShaderRegistry.loadSingle(CosmosMod.MODID, THRUST_RING);
    }
}