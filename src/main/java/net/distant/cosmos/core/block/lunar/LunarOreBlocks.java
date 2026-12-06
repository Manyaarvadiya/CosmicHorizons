package net.distant.cosmos.core.block.lunar;

import net.distant.cosmos.core.block.base.CosmosBaseBlock;
import net.distant.cosmos.core.block.base.CosmosDropExperienceBlock;
import net.minecraft.util.valueproviders.UniformInt;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.material.MapColor;

public class LunarOreBlocks {

    private static final MapColor COLOR = MapColor.COLOR_RED;
    private static final float EXPLOSION_RESISTANCE_BASALT = 3f;
    private static final float EXPLOSION_RESISTANCE_STONE  = 2f;
    private static final float EXPLOSION_RESISTANCE_TITANIUM = 4f;

    // iron ores, yes XP drop

    // iron ore hosted in basalt, harder than stone-hosted variant
    public static class BasaltIronOre extends CosmosDropExperienceBlock {
        public BasaltIronOre() {
            super(COLOR, SoundType.BASALT, 6f, EXPLOSION_RESISTANCE_BASALT, UniformInt.of(2, 4));
        }
    }

    // iron ore hosted in lunar stone
    public static class LunarIronOre extends CosmosDropExperienceBlock {
        public LunarIronOre() {
            super(COLOR, SoundType.STONE, 5f, EXPLOSION_RESISTANCE_STONE, UniformInt.of(1, 2));
        }
    }

    // gold ores, 4-8 XP on mine

    // gold ore hosted in basalt. drops 4-8 XP.
    public static class BasaltGoldOre extends CosmosDropExperienceBlock {
        public BasaltGoldOre() {
            super(COLOR, SoundType.BASALT, 6f, EXPLOSION_RESISTANCE_BASALT, UniformInt.of(4, 8));
        }
    }

    // gold ore hosted in lunar stone. drops 4-8 XP.
    public static class LunarGoldOre extends CosmosDropExperienceBlock {
        public LunarGoldOre() {
            super(COLOR, SoundType.STONE, 5f, EXPLOSION_RESISTANCE_STONE, UniformInt.of(4, 8));
        }
    }

    // titanium ores, 10-15 XP on mine

    // titanium ore hosted in basalt. drops 15-20 XP.
    public static class BasaltTitaniumOre extends CosmosDropExperienceBlock {
        public BasaltTitaniumOre() {
            super(COLOR, SoundType.BASALT, 7f, EXPLOSION_RESISTANCE_TITANIUM, UniformInt.of(15, 20));
        }
    }
}