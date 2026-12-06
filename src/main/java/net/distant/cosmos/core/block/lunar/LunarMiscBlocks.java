package net.distant.cosmos.core.block.lunar;

import net.distant.cosmos.core.block.base.CosmosSpikeBlock;
import net.distant.cosmos.core.block.base.CosmosGravityBlock;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.block.SoundType;
import net.distant.cosmos.core.block.base.CosmosBaseBlock;

public class LunarMiscBlocks {

    private static final MapColor COLOR = MapColor.COLOR_RED;
    private static final float EXPLOSION_RESISTANCE = 10f;

    public static class Dust extends CosmosGravityBlock {
        public Dust() {
            super(COLOR, SoundType.SAND, 1f, EXPLOSION_RESISTANCE);
        }
    }

    public static class Cobblestone extends CosmosBaseBlock {
        public Cobblestone() {
            super(COLOR, SoundType.STONE, 1.2f, EXPLOSION_RESISTANCE);
        }
    }

    public static class Anorthite extends CosmosBaseBlock {
        public Anorthite() {
            super(COLOR, SoundType.BONE_BLOCK, 1.2f, EXPLOSION_RESISTANCE);
        }
    }

    public static class Rubble extends CosmosBaseBlock {
        public Rubble() {
            super(COLOR, SoundType.DEEPSLATE, 1.2f, EXPLOSION_RESISTANCE);
        }
    }

    public static class CrushedBasalt extends CosmosBaseBlock {
        public CrushedBasalt() {
            super(COLOR, SoundType.BASALT, 1.2f, EXPLOSION_RESISTANCE);
        }
    }

    // basalt spike, a dripstone-style spike block found on the moon
    // <p>
    // points either UP (stalagmite) or DOWN (stalactite) and can extend
    // to a maximum height of 2 blocks (base + tip).  falls when its
    // supporting block is broken
    public static class BasaltSpike extends CosmosSpikeBlock {
        public BasaltSpike() {
            super(COLOR, SoundType.BASALT, 1.5f, EXPLOSION_RESISTANCE);
        }
    }
}