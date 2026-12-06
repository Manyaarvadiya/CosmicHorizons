package net.distant.cosmos.core.block.venus;

import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.block.SoundType;
import net.distant.cosmos.core.block.base.CosmosBaseBlock;

public class VenusMiscBlocks {

    private static final MapColor COLOR = MapColor.COLOR_RED;
    private static final SoundType SOUND = SoundType.STONE;
    private static final float DESTROY_TIME = 1.2f;
    private static final float EXPLOSION_RESISTANCE = 10f;

    public static class PyroclasticStone extends CosmosBaseBlock {
        public PyroclasticStone() {
            super(COLOR, SOUND, DESTROY_TIME, EXPLOSION_RESISTANCE);
        }
    }

    public static class ScorchedStone extends CosmosBaseBlock {
        public ScorchedStone() {
            super(COLOR, SOUND, DESTROY_TIME, EXPLOSION_RESISTANCE);
        }
    }

    public static class SearedStone extends CosmosBaseBlock {
        public SearedStone() {
            super(COLOR, SOUND, DESTROY_TIME, EXPLOSION_RESISTANCE);
        }
    }
}