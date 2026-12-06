package net.distant.cosmos.core.block.ice;

import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.core.BlockPos;

public class MiscIceBlocks {

    private static final MapColor COLOR = MapColor.ICE;
    private static final SoundType SOUND = SoundType.GLASS;
    private static final float STANDARD_DESTROY_TIME = 1f;
    private static final float STANDARD_EXPLOSION_RESISTANCE = 10f;
    private static final float DENSE_DESTROY_TIME = 1.2f;
    private static final float DENSE_EXPLOSION_RESISTANCE = 13f;

    public static class SoftIce extends Block {
        public SoftIce() {
            super(BlockBehaviour.Properties.of()
                    .mapColor(COLOR)
                    .sound(SOUND)
                    .strength(STANDARD_DESTROY_TIME, STANDARD_EXPLOSION_RESISTANCE)
                    .requiresCorrectToolForDrops());
        }

        @Override
        public int getLightBlock(BlockState state, BlockGetter worldIn, BlockPos pos) {
            return 15;
        }
    }

    public static class SoftIceBricks extends Block {
        public SoftIceBricks() {
            super(BlockBehaviour.Properties.of()
                    .mapColor(COLOR)
                    .sound(SOUND)
                    .strength(STANDARD_DESTROY_TIME, STANDARD_EXPLOSION_RESISTANCE)
                    .requiresCorrectToolForDrops());
        }

        @Override
        public int getLightBlock(BlockState state, BlockGetter worldIn, BlockPos pos) {
            return 15;
        }
    }

    // dense ice (stronger variant)
    public static class DenseIce extends Block {
        public DenseIce() {
            super(BlockBehaviour.Properties.of()
                    .mapColor(COLOR)
                    .sound(SOUND)
                    .strength(DENSE_DESTROY_TIME, DENSE_EXPLOSION_RESISTANCE)
                    .requiresCorrectToolForDrops());
        }

        @Override
        public int getLightBlock(BlockState state, BlockGetter worldIn, BlockPos pos) {
            return 15;
        }
    }

    public static class SleetIce extends Block {
        public SleetIce() {
            super(BlockBehaviour.Properties.of()
                    .mapColor(COLOR)
                    .sound(SOUND)
                    .strength(STANDARD_DESTROY_TIME, STANDARD_EXPLOSION_RESISTANCE)
                    .requiresCorrectToolForDrops());
        }

        @Override
        public int getLightBlock(BlockState state, BlockGetter worldIn, BlockPos pos) {
            return 15;
        }
    }

    public static class DryIce extends Block {
        public DryIce() {
            super(BlockBehaviour.Properties.of()
                    .mapColor(COLOR)
                    .sound(SOUND)
                    .strength(STANDARD_DESTROY_TIME, STANDARD_EXPLOSION_RESISTANCE)
                    .requiresCorrectToolForDrops()
                    .friction(0.9967F));
        }

        @Override
        public int getLightBlock(BlockState state, BlockGetter worldIn, BlockPos pos) {
            return 15;
        }
    }
}