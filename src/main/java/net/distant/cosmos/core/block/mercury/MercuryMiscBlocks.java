package net.distant.cosmos.core.block.mercury;

import net.distant.cosmos.core.block.base.CosmosGravityBlock;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.block.SoundType;
import net.distant.cosmos.core.block.base.CosmosBaseBlock;

public class MercuryMiscBlocks {

    private static final MapColor COLOR = MapColor.COLOR_RED;
    private static final float DESTROY_TIME = 1.2f;
    private static final float DUST_DESTROY_TIME = 1f;
    private static final float EXPLOSION_RESISTANCE = 10f;

    public static class ScorchedDust extends CosmosGravityBlock {
        public ScorchedDust() {
            super(COLOR, SoundType.SAND, DUST_DESTROY_TIME, EXPLOSION_RESISTANCE);
        }
    }

    public static class IronSlitstone extends CosmosBaseBlock {
        public IronSlitstone() {
            super(COLOR, SoundType.NETHER_ORE, DESTROY_TIME, EXPLOSION_RESISTANCE);
        }
    }

    public static class IronVeinstone extends CosmosBaseBlock {
        public IronVeinstone() {
            super(COLOR, SoundType.NETHERRACK, DESTROY_TIME, EXPLOSION_RESISTANCE);
        }
    }
}