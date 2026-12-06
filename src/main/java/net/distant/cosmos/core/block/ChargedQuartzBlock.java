package net.distant.cosmos.core.block;

import net.distant.cosmos.core.registry.CosmosParticles;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;

import java.util.function.Supplier;

public class ChargedQuartzBlock extends Block {
    private static final int CRYSTAL_GROWTH_SPEED = 80;

    private final Supplier<Block> growthBlock;
    private final boolean isBase;

    public static final IntegerProperty MAX_HEIGHT = IntegerProperty.create("max_height", 3, 8);

    public ChargedQuartzBlock(Properties pProperties, Supplier<Block> growthBlock, boolean isBase) {
        super(pProperties.noOcclusion());
        this.growthBlock = growthBlock;
        this.isBase = isBase;
        this.registerDefaultState(this.stateDefinition.any().setValue(MAX_HEIGHT, 3));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(MAX_HEIGHT);
    }

    @Override
    public void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean movedByPiston) {
        super.onPlace(state, level, pos, oldState, movedByPiston);

        if (!level.isClientSide && isBase) {
            level.scheduleTick(pos, this, CRYSTAL_GROWTH_SPEED);
        }
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        if (!isBase) {
            return defaultBlockState();
        }

        int maxHeight = 3 + context.getLevel().random.nextInt(6);

        return defaultBlockState().setValue(MAX_HEIGHT, maxHeight);
    }

    @Override
    public void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        //System.out.println("Ticking quartz at " + pos);

        int height = 1;
        BlockPos checkPos = pos.above();

        while (level.getBlockState(checkPos).is(growthBlock.get())) {
            height++;
            checkPos = checkPos.above();
        }

        int maxHeight = state.getValue(MAX_HEIGHT);

        if (height < maxHeight && level.isEmptyBlock(checkPos)) {
            BlockState newState = growthBlock.get().defaultBlockState();
            if (state.hasProperty(ChargedQuartzFragmentBlock.POSITION) && newState.hasProperty(ChargedQuartzFragmentBlock.POSITION)) {
                newState = newState.setValue(ChargedQuartzFragmentBlock.POSITION, state.getValue(ChargedQuartzFragmentBlock.POSITION));
            }
            level.setBlock(checkPos, newState, 3);
        }

        level.scheduleTick(pos, this, CRYSTAL_GROWTH_SPEED + random.nextInt(CRYSTAL_GROWTH_SPEED/2));
    }

    @Override
    public void animateTick(BlockState pState, Level pLevel, BlockPos pPos, RandomSource pRandom) {
        if (pRandom.nextFloat() < 0.35f) {
            Direction face = Direction.getRandom(pRandom);

            double X = pPos.getX();
            double Y = pPos.getY();
            double Z = pPos.getZ();

            switch (face) {
                case UP:
                    X += pRandom.nextDouble();
                    Y += 1.01;
                    Z += pRandom.nextDouble();
                    break;
                case DOWN:
                    X += pRandom.nextDouble();
                    Y -= 0.01;
                    Z += pRandom.nextDouble();
                    break;
                case NORTH:
                    X += pRandom.nextDouble();
                    Y += pRandom.nextDouble();
                    Z -= 0.01;
                    break;
                case SOUTH:
                    X += pRandom.nextDouble();
                    Y += pRandom.nextDouble();
                    Z += 1.01;
                    break;
                case WEST:
                    X -= 0.01;
                    Y += pRandom.nextDouble();
                    Z += pRandom.nextDouble();
                    break;
                case EAST:
                    X += 1.01;
                    Y += pRandom.nextDouble();
                    Z += pRandom.nextDouble();
                    break;
            }

            pLevel.addParticle(CosmosParticles.SHIMMER.get(), X, Y, Z, 0.0, 0.02, 0.0);
        }
    }

    @Override
    public boolean skipRendering(BlockState pState, BlockState pStateAdjacent, Direction pDirection) {
        return pStateAdjacent.is(this) ? true : super.skipRendering(pState, pStateAdjacent, pDirection);
    }
}