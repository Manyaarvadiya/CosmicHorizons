package net.distant.cosmos.core.block.venus;

import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.block.SoundType;
import net.distant.cosmos.core.block.base.CosmosBaseBlock;
import net.distant.cosmos.core.block.base.CosmosPillarBlock;

public class VenusAshstoneBlocks {

    // material properties for all ashstone variants
    private static final MapColor COLOR = MapColor.COLOR_RED;
    private static final SoundType BASE_SOUND = SoundType.STONE;
    private static final SoundType BRICK_SOUND = SoundType.DEEPSLATE_BRICKS;
    private static final float DESTROY_TIME = 1.2f;
    private static final float WEAK_DESTROY_TIME = 1.1f;
    private static final float EXPLOSION_RESISTANCE = 10f;

    public static class Base extends CosmosBaseBlock {
        public Base() {
            super(COLOR, BASE_SOUND, DESTROY_TIME, EXPLOSION_RESISTANCE);
        }
    }

    public static class Basalt extends CosmosBaseBlock {
        public Basalt() {
            super(COLOR, SoundType.BASALT, DESTROY_TIME, EXPLOSION_RESISTANCE);
        }
    }

    public static class Polished extends CosmosBaseBlock {
        public Polished() {
            super(COLOR, BASE_SOUND, DESTROY_TIME, EXPLOSION_RESISTANCE);
        }
    }

    public static class Chiseled extends CosmosBaseBlock {
        public Chiseled() {
            super(COLOR, BASE_SOUND, WEAK_DESTROY_TIME, EXPLOSION_RESISTANCE);
        }
    }

    public static class Bricks extends CosmosBaseBlock {
        public Bricks() {
            super(COLOR, BRICK_SOUND, DESTROY_TIME, EXPLOSION_RESISTANCE);
        }
    }

    public static class CrackedBricks extends CosmosBaseBlock {
        public CrackedBricks() {
            super(COLOR, BRICK_SOUND, WEAK_DESTROY_TIME, EXPLOSION_RESISTANCE);
        }
    }

    public static class Pillar extends CosmosPillarBlock {
        public Pillar() {
            super(COLOR, BASE_SOUND, DESTROY_TIME, EXPLOSION_RESISTANCE);
        }
    }
}