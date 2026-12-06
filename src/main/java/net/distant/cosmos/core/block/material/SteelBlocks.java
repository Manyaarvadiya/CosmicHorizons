package net.distant.cosmos.core.block.material;

import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.core.Direction;
import net.minecraft.core.BlockPos;

public class SteelBlocks {

    // material properties shared by all steel variants
    private static final MapColor COLOR        = MapColor.METAL;
    private static final SoundType SOUND       = SoundType.COPPER;
    private static final float DESTROY_TIME    = 1.5f;
    private static final float EXPLOSION_RESISTANCE = 15f;

    // base steel block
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

    // cut steel block
    public static class Cut extends Block {
        public Cut() {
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

    // folded steel block, rotates on placement like a log/pillar block
    public static class Folded extends Block {
        public static final EnumProperty<Direction.Axis> AXIS = BlockStateProperties.AXIS;

        public Folded() {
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

    // grooved steel block, rotates on placement like a log/pillar block
    public static class Grooved extends Block {
        public static final EnumProperty<Direction.Axis> AXIS = BlockStateProperties.AXIS;

        public Grooved() {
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

    // pitted steel block
    public static class Pitted extends Block {
        public Pitted() {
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

    // riveted steel block
    public static class Riveted extends Block {
        public Riveted() {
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

    // steel scaffolding, non-occluding, lets skylight pass through
    public static class Scaffold extends Block {
        public Scaffold() {
            super(BlockBehaviour.Properties.of()
                    .mapColor(COLOR)
                    .sound(SOUND)
                    .strength(DESTROY_TIME, EXPLOSION_RESISTANCE)
                    .noOcclusion()
                    .requiresCorrectToolForDrops());
        }

        @Override
        public boolean propagatesSkylightDown(BlockState state, BlockGetter reader, BlockPos pos) {
            return true;
        }

        @Override
        public int getLightBlock(BlockState state, BlockGetter worldIn, BlockPos pos) {
            return 0;
        }
    }
}