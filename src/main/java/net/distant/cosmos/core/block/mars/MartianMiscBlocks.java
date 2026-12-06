package net.distant.cosmos.core.block.mars;

import net.distant.cosmos.core.block.base.CosmosGravityBlock;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.block.SoundType;
import net.distant.cosmos.core.block.base.CosmosBaseBlock;

public class MartianMiscBlocks {

    private static final MapColor COLOR = MapColor.COLOR_RED;
    private static final float EXPLOSION_RESISTANCE = 10f;

    // martian clay
    public static class Clay extends CosmosBaseBlock {
        public Clay() {
            super(COLOR, SoundType.GRAVEL, 1f, EXPLOSION_RESISTANCE);
        }
    }

    // martian dust
    public static class Dust extends CosmosGravityBlock {
        public Dust() {
            super(COLOR, SoundType.SAND, 1f, EXPLOSION_RESISTANCE);
        }
    }
}