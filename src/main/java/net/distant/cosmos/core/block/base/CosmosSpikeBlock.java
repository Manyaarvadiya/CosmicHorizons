package net.distant.cosmos.core.block.base;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.FallingBlockEntity;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Fallable;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

public class CosmosSpikeBlock extends Block implements Fallable {

    public static final DirectionProperty FACING =
            DirectionProperty.create("facing", Direction.UP, Direction.DOWN);
    public static final EnumProperty<Part> PART =
            EnumProperty.create("part", Part.class);

    // facing=UP shapes
    private static final VoxelShape SINGLE_UP   = Block.box(5, 0, 5, 11, 11, 11);
    private static final VoxelShape LOWER_UP    = Block.box(3, 0, 3, 13, 16, 13);
    private static final VoxelShape UPPER_UP    = Block.box(5, 0, 5, 11, 16, 11);
    // facing=DOWN shapes
    private static final VoxelShape SINGLE_DOWN = Block.box(5, 5, 5, 11, 16, 11);
    private static final VoxelShape UPPER_DOWN  = Block.box(3, 0, 3, 13, 16, 13);
    private static final VoxelShape LOWER_DOWN  = Block.box(5, 0, 5, 11, 16, 11);

    public CosmosSpikeBlock(MapColor color, SoundType sound,
                            float destroyTime, float explosionResistance) {
        super(BlockBehaviour.Properties.of()
                .mapColor(color)
                .sound(sound)
                .strength(destroyTime, explosionResistance)
                .noOcclusion());
        this.registerDefaultState(this.stateDefinition.any()
                .setValue(FACING, Direction.UP)
                .setValue(PART, Part.SINGLE));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, PART);
    }

    // Helpers

    private static boolean isSpikeWithFacing(BlockState state, Direction facing) {
        return state.getBlock() instanceof CosmosSpikeBlock
                && state.getValue(FACING) == facing;
    }

    // valid placement: the support block (opposite side from facing) is either
    // a sturdy solid face OR an existing spike of the same facing
    // mirrors vanilla isValidPointedDripstonePlacement exactly
    private static boolean isValidPlacement(LevelReader level, BlockPos pos, Direction facing) {
        BlockPos supportPos = pos.relative(facing.getOpposite());
        BlockState supportState = level.getBlockState(supportPos);
        return supportState.isFaceSturdy(level, supportPos, facing)
                || isSpikeWithFacing(supportState, facing);
    }

    // Placement

    @Nullable
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext ctx) {
        LevelAccessor level = ctx.getLevel();
        BlockPos pos = ctx.getClickedPos();
        Direction clickedFace = ctx.getClickedFace();

        // first: check if we are clicking directly on an existing spike's tip face
        // this is the stacking case, clicking the tip face of a SINGLE to extend it
        // we detect this by checking what block was actually clicked (clickedPos offset back)
        BlockPos clickedBlock = pos.relative(clickedFace.getOpposite());
        BlockState clickedState = level.getBlockState(clickedBlock);

        if (clickedState.getBlock() instanceof CosmosSpikeBlock) {
            Direction existingFacing = clickedState.getValue(FACING);
            Part existingPart = clickedState.getValue(PART);

            // only SINGLE can be extended, reject if already 2-tall
            if (existingPart != Part.SINGLE) return null;

            // clicking the tip face:
            //   UP spike tip is the TOP face → clickedFace == UP → pos is above
            //   DOWN spike tip is the BOTTOM face → clickedFace == DOWN → pos is below
            if (existingFacing == Direction.UP && clickedFace == Direction.UP) {
                // place UPPER above the existing UP SINGLE (which becomes LOWER via onPlace)
                return this.defaultBlockState()
                        .setValue(FACING, Direction.UP)
                        .setValue(PART, Part.UPPER);
            }
            if (existingFacing == Direction.DOWN && clickedFace == Direction.DOWN) {
                // place LOWER below the existing DOWN SINGLE (which becomes UPPER via onPlace)
                return this.defaultBlockState()
                        .setValue(FACING, Direction.DOWN)
                        .setValue(PART, Part.LOWER);
            }
            // clicked a non-tip face of a spike, treat as fresh placement below
        }

        // fresh single spike placement, use vertical look direction like vanilla
        Direction preferred = ctx.getNearestLookingVerticalDirection().getOpposite();
        Direction facing = null;
        if (isValidPlacement(level, pos, preferred))                       facing = preferred;
        else if (isValidPlacement(level, pos, preferred.getOpposite()))    facing = preferred.getOpposite();
        if (facing == null) return null;

        // check the support is NOT already part of a column (only solid blocks allowed for SINGLE)
        // i.e. don't allow placing a SINGLE onto an existing LOWER/UPPER part
        BlockPos supportPos = pos.relative(facing.getOpposite());
        BlockState supportState = level.getBlockState(supportPos);
        if (isSpikeWithFacing(supportState, facing) && supportState.getValue(PART) != Part.SINGLE) {
            return null; // already at max height
        }

        return this.defaultBlockState().setValue(FACING, facing).setValue(PART, Part.SINGLE);
    }

    @Override
    public void onPlace(BlockState state, Level level, BlockPos pos,
                        BlockState oldState, boolean isMoving) {
        if (level.isClientSide) return;
        Direction facing = state.getValue(FACING);
        Part part = state.getValue(PART);
        if (facing == Direction.UP && part == Part.UPPER) {
            promoteToRoot(level, pos.below(), Direction.UP, Part.LOWER);
        } else if (facing == Direction.DOWN && part == Part.LOWER) {
            promoteToRoot(level, pos.above(), Direction.DOWN, Part.UPPER);
        }
    }

    private void promoteToRoot(Level level, BlockPos rootPos, Direction facing, Part rootPart) {
        BlockState s = level.getBlockState(rootPos);
        if (s.getBlock() instanceof CosmosSpikeBlock
                && s.getValue(FACING) == facing
                && s.getValue(PART) == Part.SINGLE) {
            level.setBlock(rootPos, s.setValue(PART, rootPart), 3);
        }
    }

    // Survival

    @Override
    public boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        Direction facing = state.getValue(FACING);
        Part part = state.getValue(PART);

        if (facing == Direction.UP) {
            return switch (part) {
                case SINGLE ->
                    // SINGLE needs a solid surface below only, not another spike
                        level.getBlockState(pos.below()).isFaceSturdy(level, pos.below(), Direction.UP);
                case LOWER ->
                    // LOWER (root) needs solid surface below
                        level.getBlockState(pos.below()).isFaceSturdy(level, pos.below(), Direction.UP);
                case UPPER -> {
                    // UPPER (tip) needs LOWER or SINGLE directly below (SINGLE accepted
                    // because canSurvive runs before onPlace promotes SINGLE->LOWER)
                    BlockState below = level.getBlockState(pos.below());
                    yield isSpikeWithFacing(below, Direction.UP)
                            && (below.getValue(PART) == Part.LOWER
                            || below.getValue(PART) == Part.SINGLE);
                }
            };
        } else { // DOWN
            return switch (part) {
                case SINGLE ->
                    // SINGLE needs a solid surface above only, not another spike
                        level.getBlockState(pos.above()).isFaceSturdy(level, pos.above(), Direction.DOWN);
                case UPPER ->
                    // UPPER (root) needs solid surface above
                        level.getBlockState(pos.above()).isFaceSturdy(level, pos.above(), Direction.DOWN);
                case LOWER -> {
                    // LOWER (tip) needs UPPER or SINGLE directly above
                    BlockState above = level.getBlockState(pos.above());
                    yield isSpikeWithFacing(above, Direction.DOWN)
                            && (above.getValue(PART) == Part.UPPER
                            || above.getValue(PART) == Part.SINGLE);
                }
            };
        }
    }

    @Override
    public BlockState updateShape(BlockState state, Direction direction,
                                  BlockState neighborState, LevelAccessor level,
                                  BlockPos pos, BlockPos neighborPos) {
        if (direction != Direction.UP && direction != Direction.DOWN) return state;

        if (!state.canSurvive(level, pos)) {
            level.scheduleTick(pos, this, 2);
            return state;
        }

        Direction facing = state.getValue(FACING);
        Part part = state.getValue(PART);

        // root reverts to SINGLE when its tip partner disappears
        if (facing == Direction.UP && part == Part.LOWER) {
            BlockState above = level.getBlockState(pos.above());
            if (!isSpikeWithFacing(above, Direction.UP) || above.getValue(PART) != Part.UPPER) {
                return state.setValue(PART, Part.SINGLE);
            }
        } else if (facing == Direction.DOWN && part == Part.UPPER) {
            BlockState below = level.getBlockState(pos.below());
            if (!isSpikeWithFacing(below, Direction.DOWN) || below.getValue(PART) != Part.LOWER) {
                return state.setValue(PART, Part.SINGLE);
            }
        }

        return state;
    }

    // falling, stalactites fall as entities, stalagmites break in place

    @Override
    public void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (state.getValue(FACING) == Direction.UP) {
            if (!state.canSurvive(level, pos)) {
                level.destroyBlock(pos, true);
            }
        } else {
            if (!state.canSurvive(level, pos)) {
                spawnFallingStalactite(state, level, pos);
            }
        }
    }

    private static void spawnFallingStalactite(BlockState state, ServerLevel level, BlockPos pos) {
        BlockPos.MutableBlockPos mutable = pos.mutable();

        // if called on the LOWER tip, walk up to the UPPER root first
        if (state.getValue(PART) == Part.LOWER) {
            mutable.move(Direction.UP);
            BlockState above = level.getBlockState(mutable);
            if (isSpikeWithFacing(above, Direction.DOWN)) {
                state = above;
            } else {
                mutable.move(Direction.DOWN);
                state = level.getBlockState(mutable);
            }
        }

        BlockPos columnTop = mutable.immutable();

        // walk downward spawning falling entities; only the tip gets setHurtsEntities
        for (BlockState current = state;
             current.getBlock() instanceof CosmosSpikeBlock
                     && current.getValue(FACING) == Direction.DOWN;
             current = level.getBlockState(mutable)) {

            FallingBlockEntity entity = FallingBlockEntity.fall(level, mutable.immutable(), current);

            boolean isTip = current.getValue(PART) == Part.LOWER
                    || current.getValue(PART) == Part.SINGLE;
            if (isTip) {
                int height = Math.max(1 + columnTop.getY() - mutable.getY(), 6);
                entity.setHurtsEntities(1.0f * height, 40);
                break;
            }

            mutable.move(Direction.DOWN);
        }
    }

    // fallable callbacks, mirror vanilla PointedDripstoneBlock exactly

    @Override
    public void onBrokenAfterFall(Level level, BlockPos pos, FallingBlockEntity entity) {
        if (!entity.isSilent()) {
            level.levelEvent(1045, pos, 0);
        }
    }

    @Override
    public net.minecraft.world.damagesource.DamageSource getFallDamageSource(Entity entity) {
        return entity.damageSources().fallingStalactite(entity);
    }

    // damage, fallOn only, exactly like vanilla dripstone, NO entityInside

    @Override
    public void fallOn(Level level, BlockState state, BlockPos pos, Entity entity, float fallDistance) {
        Direction facing = state.getValue(FACING);
        Part part = state.getValue(PART);
        boolean isUprightTip = facing == Direction.UP
                && (part == Part.SINGLE || part == Part.UPPER);
        if (isUprightTip) {
            entity.causeFallDamage(fallDistance + 2.0f, 2.0f, level.damageSources().stalagmite());
        } else {
            super.fallOn(level, state, pos, entity, fallDistance);
        }
    }

    // Shape

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level,
                               BlockPos pos, CollisionContext context) {
        Direction facing = state.getValue(FACING);
        Part part = state.getValue(PART);
        if (facing == Direction.UP) {
            return switch (part) {
                case SINGLE -> SINGLE_UP;
                case LOWER  -> LOWER_UP;
                case UPPER  -> UPPER_UP;
            };
        } else {
            return switch (part) {
                case SINGLE -> SINGLE_DOWN;
                case UPPER  -> UPPER_DOWN;
                case LOWER  -> LOWER_DOWN;
            };
        }
    }

    @Override
    public int getLightBlock(BlockState state, BlockGetter world, BlockPos pos) { return 0; }

    // part enum

    public enum Part implements net.minecraft.util.StringRepresentable {
        SINGLE("single"), LOWER("lower"), UPPER("upper");
        private final String name;
        Part(String name) { this.name = name; }
        @Override public String getSerializedName() { return name; }

        @Override public String toString() { return name; }
    }
}