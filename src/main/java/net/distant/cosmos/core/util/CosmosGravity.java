package net.distant.cosmos.core.util;

import net.distant.cosmos.api.universe.Cosmos;
import net.minecraft.world.entity.Entity;

public final class CosmosGravity {

    private static final String DIM_OVERWORLD = "minecraft:overworld";
    private static final String DIM_NETHER = "minecraft:the_nether";
    private static final String DIM_END = "minecraft:the_end";

    private CosmosGravity() {}

    public static boolean isCosmosDimension(Entity entity) {
        return isCosmosDimensionId(entity.level().dimension().location().toString());
    }

    public static boolean isCosmosDimensionId(String dimensionId) {
        if (isVanilla(dimensionId)) return false;
        return Cosmos.findStarScapeByDimension(dimensionId) != null;
    }

    public static double getMultiplier(Entity entity) {
        return getMultiplierForDimension(entity.level().dimension().location().toString());
    }

    public static double getMultiplierForDimension(String dimensionId) {
        if (isVanilla(dimensionId)) return 1.0;
        if (Cosmos.findStarScapeByDimension(dimensionId) == null) return 1.0;
        return Cosmos.getGravity(dimensionId);
    }

    public static double scaleGravity(Entity entity, double vanillaGravity) {
        return vanillaGravity * getMultiplier(entity);
    }

    private static boolean isVanilla(String dimensionId) {
        return dimensionId == null
                || DIM_OVERWORLD.equals(dimensionId)
                || DIM_NETHER.equals(dimensionId)
                || DIM_END.equals(dimensionId);
    }
}