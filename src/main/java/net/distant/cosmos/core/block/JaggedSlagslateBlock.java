package net.distant.cosmos.core.block;

import net.distant.cosmos.core.registry.CosmosBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.item.FallingBlockEntity;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.*;
import net.minecraft.world.level.block.state.properties.*;
import net.minecraft.world.level.material.*;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.*;
import org.jetbrains.annotations.Nullable;

public class JaggedSlagslateBlock extends Block implements Fallable, SimpleWaterloggedBlock {

    public static final DirectionProperty TIP_DIRECTION = BlockStateProperties.VERTICAL_DIRECTION;
    public static final EnumProperty<DripstoneThickness> THICKNESS = BlockStateProperties.DRIPSTONE_THICKNESS;
    public static final BooleanProperty WATERLOGGED = BlockStateProperties.WATERLOGGED;

    protected static final VoxelShape TIP_MERGE_SHAPE = Block.box(5.0D, 0.0D, 5.0D, 11.0D, 16.0D, 11.0D);
    protected static final VoxelShape TIP_SHAPE_UP = Block.box(5.0D, 0.0D, 5.0D, 11.0D, 11.0D, 11.0D);
    protected static final VoxelShape TIP_SHAPE_DOWN = Block.box(5.0D, 5.0D, 5.0D, 11.0D, 16.0D, 11.0D);
    protected static final VoxelShape FRUSTUM_SHAPE = Block.box(4.0D, 0.0D, 4.0D, 12.0D, 16.0D, 12.0D);
    protected static final VoxelShape MIDDLE_SHAPE = Block.box(3.0D, 0.0D, 3.0D, 13.0D, 16.0D, 13.0D);
    protected static final VoxelShape BASE_SHAPE = Block.box(2.0D, 0.0D, 2.0D, 14.0D, 16.0D, 14.0D);

    public JaggedSlagslateBlock(Properties pProperties) {
        super(pProperties);
        this.registerDefaultState(this.stateDefinition.any().setValue(TIP_DIRECTION, Direction.UP).setValue(THICKNESS, DripstoneThickness.TIP).setValue(WATERLOGGED, false));
    }

    @Override
    public VoxelShape getShape(BlockState pState, BlockGetter pLevel, BlockPos pPos, CollisionContext pContext) {
        DripstoneThickness thickness = pState.getValue(THICKNESS);
        VoxelShape voxelShape;
        switch (thickness) {
            case TIP_MERGE -> voxelShape = TIP_MERGE_SHAPE;
            case TIP -> voxelShape = pState.getValue(TIP_DIRECTION) == Direction.DOWN ? TIP_SHAPE_DOWN : TIP_SHAPE_UP;
            case FRUSTUM -> voxelShape = FRUSTUM_SHAPE;
            case MIDDLE -> voxelShape = MIDDLE_SHAPE;
            default -> voxelShape = BASE_SHAPE;
        }

        Vec3 offset = pState.getOffset(pLevel, pPos);
        return voxelShape.move(offset.x, 0.0D, offset.z);
    }

    @Override
    public VoxelShape getOcclusionShape(BlockState pState, BlockGetter pLevel, BlockPos pPos) {
        return Shapes.empty();
    }

    @Override
    public boolean isCollisionShapeFullBlock(BlockState pState, BlockGetter pLevel, BlockPos pPos) {
        return false;
    }

    @Override
    public float getMaxHorizontalOffset() {
        return 0.125F;
    }

    @Override
    public boolean isPathfindable(BlockState pState, BlockGetter pLevel, BlockPos pPos, PathComputationType pType) {
        return false;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(TIP_DIRECTION, THICKNESS, WATERLOGGED);
    }

    @Nullable
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext pContext) {
        LevelAccessor Level = pContext.getLevel();
        BlockPos Pos = pContext.getClickedPos();
        Direction direction = pContext.getNearestLookingVerticalDirection().getOpposite();
        Direction direction1 = calculateTipDirection(Level, Pos, direction);
        if (direction1 == null) {
            return null;
        } else {
            boolean merge = !pContext.isSecondaryUseActive();
            DripstoneThickness thickness = calculateDripstoneThickness(Level, Pos, direction1, merge);
            return this.defaultBlockState().setValue(TIP_DIRECTION, direction1).setValue(THICKNESS, thickness).setValue(WATERLOGGED, Level.getFluidState(Pos).getType() == Fluids.WATER);
        }
    }

    @Override
    public boolean canSurvive(BlockState pState, LevelReader pLevel, BlockPos pPos) {
        return isValidPointedPlacement(pLevel, pPos, pState.getValue(TIP_DIRECTION));
    }

    @Override
    public BlockState updateShape(BlockState pState, Direction pDirection, BlockState neighborState, LevelAccessor pLevel, BlockPos pPos, BlockPos neighborPos) {
        if (pState.getValue(WATERLOGGED)) {
            pLevel.scheduleTick(pPos, Fluids.WATER, Fluids.WATER.getTickDelay(pLevel));
        }

        if (pDirection != Direction.UP && pDirection != Direction.DOWN) {
            return pState;
        } else {
            Direction tipDirection = pState.getValue(TIP_DIRECTION);
            if (tipDirection == Direction.DOWN && pLevel.getBlockTicks().hasScheduledTick(pPos, this)) {
                return pState;
            } else if (pDirection == tipDirection.getOpposite() && !this.canSurvive(pState, pLevel, pPos)){
                if (tipDirection == Direction.DOWN) {
                    pLevel.scheduleTick(pPos, this, 2);
                } else {
                    pLevel.scheduleTick(pPos, this, 1);
                }

                return pState;
            } else {
                boolean flag = pState.getValue(THICKNESS) == DripstoneThickness.TIP_MERGE;
                DripstoneThickness dripstonethickness = calculateDripstoneThickness(pLevel, pPos, tipDirection, flag);
                return pState.setValue(THICKNESS, dripstonethickness);
            }
        }
    }

    @Override
    public void tick(BlockState pState, ServerLevel pLevel, BlockPos pPos, RandomSource pRandom) {
        if (!this.canSurvive(pState, pLevel, pPos)) {
            if (isStalagmite(pState)) {
                pLevel.destroyBlock(pPos, true);
            } else {
                spawnFallingStructure(pState, pLevel, pPos);
            }
        }
    }

    private static void spawnFallingStructure(BlockState pState, ServerLevel pLevel, BlockPos pPos) {
        BlockPos.MutableBlockPos mutable = pPos.mutable();

        for (BlockState current = pState; isStalactite(current); current = pLevel.getBlockState(mutable)) {
            FallingBlockEntity fallingblockentity = FallingBlockEntity.fall(pLevel, mutable, current);
            if (isTip(current, true)) {
                int i = Math.max(1 + pPos.getY() - mutable.getY(), 6);
                float f = 1.0F * (float)i;
                fallingblockentity.setHurtsEntities(f, 40);
                break;
            }
            mutable.move(Direction.DOWN);
        }
    }

    @Nullable
    private static Direction calculateTipDirection(LevelReader pLevel, BlockPos pPos, Direction preferredDirection) {
        Direction Direction;

        if (isValidPointedPlacement(pLevel, pPos, preferredDirection)) {
            return preferredDirection;
        } else {
            if (!isValidPointedPlacement(pLevel, pPos, preferredDirection.getOpposite())) {
                return null;
            }
            Direction = preferredDirection.getOpposite();
        }

        return Direction;
    }

    private static DripstoneThickness calculateDripstoneThickness(LevelReader pLevel, BlockPos pPos, Direction pDirection, boolean merge) {
        Direction opposite = pDirection.getOpposite();
        BlockState forward = pLevel.getBlockState(pPos.relative(pDirection));
        if (isJaggedSlagslateWithDirection(forward, opposite)) {
            return !merge && forward.getValue(THICKNESS) != DripstoneThickness.TIP_MERGE ? DripstoneThickness.TIP : DripstoneThickness.TIP_MERGE;
        } else if (!isJaggedSlagslateWithDirection(forward, pDirection)) {
            return DripstoneThickness.TIP;
        } else {
            DripstoneThickness thickness = forward.getValue(THICKNESS);
            if (thickness != DripstoneThickness.TIP && thickness != DripstoneThickness.TIP_MERGE) {
                BlockState behind = pLevel.getBlockState(pPos.relative(opposite));
                return !isJaggedSlagslateWithDirection(behind, pDirection) ? DripstoneThickness.BASE : DripstoneThickness.MIDDLE;
            } else {
                return DripstoneThickness.FRUSTUM;
            }
        }
    }

    private static boolean isValidPointedPlacement(LevelReader pLevel, BlockPos pPos, Direction pDirection) {
        BlockPos supportPos = pPos.relative(pDirection.getOpposite());
        BlockState supportState = pLevel.getBlockState(supportPos);
        return supportState.isFaceSturdy(pLevel, supportPos, pDirection) || isJaggedSlagslateWithDirection(supportState, pDirection);
    }

    private static boolean isJaggedSlagslateWithDirection(BlockState pState, Direction pDirection) {
        return pState.is(CosmosBlocks.JAGGED_SLAGSLATE.get()) && pState.getValue(TIP_DIRECTION) == pDirection;
    }

    private static boolean isStalactite(BlockState pState) {
        return isJaggedSlagslateWithDirection(pState, Direction.DOWN);
    }

    private static boolean isStalagmite(BlockState pState) {
        return isJaggedSlagslateWithDirection(pState, Direction.UP);
    }

    private static boolean isTip(BlockState pState, boolean p_154155_) {
        if (!(pState.is(CosmosBlocks.JAGGED_SLAGSLATE.get()))) {
            return false;
        } else {
            DripstoneThickness dripstonethickness = pState.getValue(THICKNESS);
            return dripstonethickness == DripstoneThickness.TIP || p_154155_ && dripstonethickness == DripstoneThickness.TIP_MERGE;
        }
    }

    @Override
    public FluidState getFluidState(BlockState pState) {
        return pState.getValue(WATERLOGGED) ? Fluids.WATER.getSource(false) : super.getFluidState(pState);
    }
}