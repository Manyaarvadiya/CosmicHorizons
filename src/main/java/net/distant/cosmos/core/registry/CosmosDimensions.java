package net.distant.cosmos.core.registry;

import net.distant.cosmos.CosmosMod;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.dimension.DimensionType;
import net.minecraft.world.level.dimension.LevelStem;

public class CosmosDimensions {
    public static final ResourceKey<LevelStem> MOON_KEY = ResourceKey.create(Registries.LEVEL_STEM,
            new ResourceLocation(CosmosMod.MODID, "moon"));
    public static final ResourceKey<Level> MOON_LEVEL_KEY = ResourceKey.create(Registries.DIMENSION,
            new ResourceLocation(CosmosMod.MODID, "moon"));
    public static final ResourceKey<DimensionType> MOON_TYPE = ResourceKey.create(Registries.DIMENSION_TYPE,
            new ResourceLocation(CosmosMod.MODID, "moon_type"));
}
