package net.distant.cosmos.core.world.feature;

import com.mojang.serialization.Codec;
import net.distant.cosmos.core.block.base.CosmosSpikeBlock;
import net.distant.cosmos.core.registry.CosmosBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.DripstoneClusterConfiguration;

import java.util.HashSet;
import java.util.Set;

public class MoonSpikesFeature extends Feature<DripstoneClusterConfiguration> {
    public MoonSpikesFeature(Codec<DripstoneClusterConfiguration> codec) {
        super(codec);
    }

    @Override
    public boolean place(FeaturePlaceContext<DripstoneClusterConfiguration> context) {
        WorldGenLevel level = context.level();
        BlockPos origin = context.origin();
        RandomSource rand = level.getRandom();

        int clusterSize = 3 + rand.nextInt(3);
        int clusterRadius = 2 + rand.nextInt(2);

        Set<BlockPos> usedPositions = new HashSet<>();

        for (int i = 0; i < clusterSize; i++) {
            int dx = rand.nextInt(clusterRadius * 2 + 1) - clusterRadius;
            int dz = rand.nextInt(clusterRadius * 2 + 1) - clusterRadius;
            BlockPos newPos = origin.offset(dx, 0, dz);

            generateFloorSpike(level, newPos, rand, usedPositions);
            generateCeilingSpike(level, newPos, rand, usedPositions);
        }

        return true;
    }

    private void generateFloorSpike(WorldGenLevel level, BlockPos origin, RandomSource rand, Set<BlockPos> usedPositions) {
        BlockPos base = origin;
        while (base.getY() > level.getMinBuildHeight() && level.isEmptyBlock(base)) {
            base = base.below();
        }

        BlockPos spikeBase = base.above();

        BlockState below = level.getBlockState(base);
        if (!level.isEmptyBlock(spikeBase) || usedPositions.contains(spikeBase) || below.getBlock() instanceof CosmosSpikeBlock) {
            return;
        }

        int height = 1 + rand.nextInt(2);

        for (int i = 0; i < height; i++) {
            BlockPos check = spikeBase.above(i);
            if (!level.isEmptyBlock(check) || usedPositions.contains(check))  {
                return;
            }
        }

        if (height == 1) {
            setSpike(level, spikeBase, CosmosSpikeBlock.Part.SINGLE, Direction.UP, usedPositions);
        } else {
            setSpike(level, spikeBase, CosmosSpikeBlock.Part.LOWER, Direction.UP, usedPositions);
            setSpike(level, spikeBase.above(1), CosmosSpikeBlock.Part.UPPER, Direction.UP, usedPositions);
        }
    }

    private void generateCeilingSpike(WorldGenLevel level, BlockPos origin, RandomSource rand, Set<BlockPos> usedPositions) {
        BlockPos base = origin;
        while (base.getY() < level.getMaxBuildHeight() && level.isEmptyBlock(base)) {
            base = base.above();
        }

        BlockPos spikeBase = base.below();

        BlockState above = level.getBlockState(base);
        if (!level.isEmptyBlock(spikeBase) || usedPositions.contains(spikeBase) || above.getBlock() instanceof CosmosSpikeBlock)  {
            return;
        }

        int height = 1 + rand.nextInt(2);

        for (int i = 0; i < height; i++) {
            BlockPos check = spikeBase.below(i);
            if (!level.isEmptyBlock(check) || usedPositions.contains(check)) {
                return;
            }
        }

        if (height == 1) {
            setSpike(level, spikeBase, CosmosSpikeBlock.Part.SINGLE, Direction.DOWN, usedPositions);
        } else {
            setSpike(level, spikeBase, CosmosSpikeBlock.Part.UPPER, Direction.DOWN, usedPositions);
            setSpike(level, spikeBase.below(1), CosmosSpikeBlock.Part.LOWER, Direction.DOWN, usedPositions);
        }
    }

    private void setSpike(WorldGenLevel level, BlockPos pos, CosmosSpikeBlock.Part part, Direction facing, Set<BlockPos> usedPositions) {
        level.setBlock(pos, CosmosBlocks.BASALT_SPIKE.get().defaultBlockState().setValue(CosmosSpikeBlock.PART, part).setValue(CosmosSpikeBlock.FACING, facing), 3);
        usedPositions.add(pos.immutable());
    }
}