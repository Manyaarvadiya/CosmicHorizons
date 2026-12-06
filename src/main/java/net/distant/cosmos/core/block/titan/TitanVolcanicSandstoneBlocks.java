package net.distant.cosmos.core.block.titan;

import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.block.SoundType;
import net.distant.cosmos.core.block.base.CosmosBaseBlock;

public class TitanVolcanicSandstoneBlocks {

    // material properties for all volcanic sandstone variants
    private static final MapColor COLOR = MapColor.COLOR_RED;
    private static final SoundType SOUND = SoundType.STONE;
    private static final float DESTROY_TIME = 1.2f;
    private static final float EXPLOSION_RESISTANCE = 10f;

    public static class Base extends CosmosBaseBlock {
        public Base() {
            super(COLOR, SOUND, DESTROY_TIME, EXPLOSION_RESISTANCE);
        }
    }

    public static class Smooth extends CosmosBaseBlock {
        public Smooth() {
            super(COLOR, SOUND, DESTROY_TIME, EXPLOSION_RESISTANCE);
        }
    }

    public static class Chiseled extends CosmosBaseBlock {
        public Chiseled() {
            super(COLOR, SOUND, DESTROY_TIME, EXPLOSION_RESISTANCE);
        }
    }

    public static class Cut extends CosmosBaseBlock {
        public Cut() {
            super(COLOR, SOUND, DESTROY_TIME, EXPLOSION_RESISTANCE);
        }
    }
}