package net.distant.cosmos.core.block.pluto;

import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.core.BlockPos;

public class PlutoMiscBlocks {

    private static final MapColor COLOR = MapColor.COLOR_RED;
    private static final SoundType SOUND = SoundType.SNOW;
    private static final float DESTROY_TIME = 1f;
    private static final float EXPLOSION_RESISTANCE = 10f;

    // red snow - basic block
    public static class RedSnow extends Block {
        public RedSnow() {
            super(BlockBehaviour.Properties.of()
                    .mapColor(COLOR)
                    .sound(SOUND)
                    .strength(DESTROY_TIME, EXPLOSION_RESISTANCE));
        }

        @Override
        public int getLightBlock(BlockState state, BlockGetter worldIn, BlockPos pos) {
            return 15;
        }
    }

    // packed red snow - requires correct tool for drops
    public static class PackedRedSnow extends Block {
        public PackedRedSnow() {
            super(BlockBehaviour.Properties.of()
                    .mapColor(COLOR)
                    .sound(SOUND)
                    .strength(DESTROY_TIME, EXPLOSION_RESISTANCE)
                    .requiresCorrectToolForDrops());
        }

        @Override
        public int getLightBlock(BlockState state, BlockGetter worldIn, BlockPos pos) {
            return 15;
        }
    }
}