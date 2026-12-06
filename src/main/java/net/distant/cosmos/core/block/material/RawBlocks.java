package net.distant.cosmos.core.block.material;

import net.distant.cosmos.core.block.base.CosmosDropExperienceBlock;
import net.distant.cosmos.core.block.base.CosmosFixedPillarBlock;
import net.minecraft.util.valueproviders.UniformInt;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.material.MapColor;

public class RawBlocks {

    private static final MapColor COLOR = MapColor.COLOR_RED;
    // Graphite

    // graphite block. silvery-grey, stone-like sound, iron-tool required.
    public static class Graphite extends CosmosFixedPillarBlock {
        public Graphite() {
            super(MapColor.COLOR_GRAY, SoundType.STONE, 5f, 6f);
        }
    }

    // Carbon

    // carbon block. deep black, deepslate sound, iron-tool required.
    public static class Carbon extends CosmosFixedPillarBlock {
        public Carbon() {
            super(MapColor.COLOR_BLACK, SoundType.DEEPSLATE, 5f, 6f);
        }
    }

    public static class IronRichDeepslate extends CosmosDropExperienceBlock {
        public IronRichDeepslate() {
            super(COLOR, SoundType.DEEPSLATE, 1.35f, 2f, UniformInt.of(10, 15));
        }
    }
}