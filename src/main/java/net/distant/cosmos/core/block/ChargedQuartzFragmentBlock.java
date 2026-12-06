package net.distant.cosmos.core.block;

import net.distant.cosmos.core.registry.CosmosParticles;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

import java.util.function.Supplier;

public class ChargedQuartzFragmentBlock extends ChargedQuartzBlock {
    private static final VoxelShape CENTER = Block.box(4, 0, 4, 12, 16, 12);
    private static final VoxelShape NORTH_WEST = Block.box(0, 0, 0, 8, 16, 8);
    private static final VoxelShape NORTH_EAST = Block.box(8, 0, 0, 16, 16, 8);
    private static final VoxelShape SOUTH_WEST = Block.box(0, 0, 8, 8, 16, 16);
    private static final VoxelShape SOUTH_EAST = Block.box(8, 0, 8, 16, 16, 16);

    public static final EnumProperty<QuartzFragmentBlockstate> POSITION = EnumProperty.create("position", QuartzFragmentBlockstate.class);

    public ChargedQuartzFragmentBlock(Properties pProperties, Supplier<Block> growthBlock, boolean isBase) {
        super(pProperties, growthBlock, isBase);
        this.registerDefaultState(this.stateDefinition.any().setValue(POSITION, QuartzFragmentBlockstate.CENTER));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(POSITION);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        BlockState state = super.getStateForPlacement(context);

        Vec3 click = context.getClickLocation();
        BlockPos pos = context.getClickedPos();

        double localX = click.x - pos.getX();
        double localZ = click.z - pos.getZ();

        QuartzFragmentBlockstate fragmentPosition;

        double edge = 0.35;

        boolean west = localX < edge;
        boolean east = localX > 1.0 - edge;

        boolean north = localZ < edge;
        boolean south = localZ > 1.0 - edge;

        if (north && west) {
            fragmentPosition = QuartzFragmentBlockstate.NORTH_WEST;
        }
        else if (north && east) {
            fragmentPosition = QuartzFragmentBlockstate.NORTH_EAST;
        }
        else if (south && west) {
            fragmentPosition = QuartzFragmentBlockstate.SOUTH_WEST;
        }
        else if (south && east) {
            fragmentPosition = QuartzFragmentBlockstate.SOUTH_EAST;
        }
        else {
            fragmentPosition = QuartzFragmentBlockstate.CENTER;
        }

        return state.setValue(POSITION, fragmentPosition);
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {

        return switch (state.getValue(POSITION)) {
            case CENTER -> CENTER;
            case NORTH_WEST -> NORTH_WEST;
            case NORTH_EAST -> NORTH_EAST;
            case SOUTH_WEST -> SOUTH_WEST;
            case SOUTH_EAST -> SOUTH_EAST;
        };
    }

    @Override
    public void animateTick(BlockState pState, Level pLevel, BlockPos pPos, RandomSource pRandom) {
        if (pRandom.nextFloat() < 0.5f) {

            double X = pPos.getX() + pRandom.nextDouble();
            double Y = pPos.getY() + 0.1;
            double Z = pPos.getZ() + pRandom.nextDouble();

            pLevel.addParticle(CosmosParticles.SHIMMER.get(), X, Y, Z, 0.0, 0.02, 0.0);
        }
    }

    @Override
    public boolean skipRendering(BlockState pState, BlockState pStateAdjacent, Direction pDirection) {
        return false;
    }
}