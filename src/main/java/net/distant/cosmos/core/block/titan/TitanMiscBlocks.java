package net.distant.cosmos.core.block.titan;

import net.distant.cosmos.core.block.base.CosmosGravityBlock;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.block.SoundType;

public class TitanMiscBlocks {

    private static final MapColor COLOR = MapColor.COLOR_RED;
    private static final float DESTROY_TIME = 1.2f;
    private static final float SAND_DESTROY_TIME = 1f;
    private static final float EXPLOSION_RESISTANCE = 10f;

    // volcanic sand
    public static class VolcanicSand extends CosmosGravityBlock {
        public VolcanicSand() {
            super(COLOR, SoundType.SAND, SAND_DESTROY_TIME, EXPLOSION_RESISTANCE);
        }
    }
}