package net.distant.cosmos.core.block.ice;

import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.core.Direction;
import net.minecraft.core.BlockPos;

public class BrashIceBlocks {

    // material properties for all brash ice variants
    private static final MapColor COLOR = MapColor.ICE;
    private static final SoundType SOUND = SoundType.GLASS;
    private static final float DESTROY_TIME = 1f;
    private static final float EXPLOSION_RESISTANCE = 10f;

    public static class Base extends Block {
        public Base() {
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

    public static class Polished extends Block {
        public Polished() {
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

    public static class Chiseled extends Block {
        public Chiseled() {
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

    public static class Bricks extends Block {
        public Bricks() {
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

    public static class Cracked extends Block {
        public Cracked() {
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

    public static class CrackedBricks extends Block {
        public CrackedBricks() {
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

    public static class Pillar extends Block {
        public static final EnumProperty<Direction.Axis> AXIS = BlockStateProperties.AXIS;

        public Pillar() {
            super(BlockBehaviour.Properties.of()
                    .mapColor(COLOR)
                    .sound(SOUND)
                    .strength(DESTROY_TIME, EXPLOSION_RESISTANCE)
                    .requiresCorrectToolForDrops());
            this.registerDefaultState(this.stateDefinition.any().setValue(AXIS, Direction.Axis.Y));
        }

        @Override
        public int getLightBlock(BlockState state, BlockGetter worldIn, BlockPos pos) {
            return 15;
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
            super.createBlockStateDefinition(builder);
            builder.add(AXIS);
        }

        @Override
        public BlockState getStateForPlacement(BlockPlaceContext context) {
            return super.getStateForPlacement(context).setValue(AXIS, context.getClickedFace().getAxis());
        }

        @Override
        public BlockState rotate(BlockState state, Rotation rot) {
            if (rot == Rotation.CLOCKWISE_90 || rot == Rotation.COUNTERCLOCKWISE_90) {
                if (state.getValue(AXIS) == Direction.Axis.X) {
                    return state.setValue(AXIS, Direction.Axis.Z);
                } else if (state.getValue(AXIS) == Direction.Axis.Z) {
                    return state.setValue(AXIS, Direction.Axis.X);
                }
            }
            return state;
        }
    }
}