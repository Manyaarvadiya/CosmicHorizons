package net.distant.cosmos.core.world.feature;

import com.mojang.serialization.Codec;
import net.distant.cosmos.core.registry.CosmosBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;

public class RandomlyOpenedBubblesFeature extends Feature<NoneFeatureConfiguration> {
    public RandomlyOpenedBubblesFeature(Codec<NoneFeatureConfiguration> codec) {
        super(codec);
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context) {
        WorldGenLevel Level = context.level();
        BlockPos Origin = context.origin();
        RandomSource Random = context.random();
        BlockState thisBubblesBlock;

        int RandomBlockID = Random.nextInt(3);

        thisBubblesBlock = switch (RandomBlockID) {
            case 1 -> CosmosBlocks.CRUSHED_BASALT.get().defaultBlockState();
            case 2 -> Blocks.SMOOTH_BASALT.defaultBlockState();
            default -> Blocks.BLACKSTONE.defaultBlockState();
        };

        int surfaceY = Level.getHeight(Heightmap.Types.WORLD_SURFACE_WG, Origin.getX(), Origin.getZ());
        BlockPos surfacePos = new BlockPos(Origin.getX(), surfaceY, Origin.getZ());

        if (!Level.getBlockState(surfacePos.below()).is(CosmosBlocks.TAGS.MOON_BOILED_FIELDS_SURFACE_BLOCKS)) {
            return false;
        }

        int Radius = 4 + Random.nextInt(3);

        for (BlockPos pos : BlockPos.betweenClosed(surfacePos.offset(-Radius, -Radius, -Radius), surfacePos.offset(Radius, Radius, Radius))) {
            if (surfacePos.distSqr(pos) <= Radius * Radius) {
                if (Level.getBlockState(pos).is(CosmosBlocks.CRUSHED_BASALT.get()) || Level.getBlockState(pos).is(Blocks.SMOOTH_BASALT) || Level.getBlockState(pos).is(Blocks.BLACKSTONE)) {
                    return false;
                }
            }
        }

        int OpeningSize = Random.nextInt(2);

        for (int X = -Radius; X <= Radius; X++) {
            for (int Z = -Radius; Z <= Radius; Z++) {
                for (int Y = -Radius; Y <= Radius; Y++) {
                    double dist = Math.sqrt(X * X + Y * Y + Z * Z);

                    if ((dist <= Radius && dist >= Radius - 1.2) || (dist <= Radius && Y == 0)) {
                        if (Y >= Radius - OpeningSize) {
                            continue;
                        }

                        BlockPos placePos = surfacePos.offset(X, Y, Z);
                        int RandomGroundBlock = Random.nextInt(15);

                        if (dist <= Radius - 1.2 && Y <= 0) {
                            if (RandomGroundBlock >= 13) {
                                if(RandomGroundBlock == 14 && thisBubblesBlock == CosmosBlocks.CRUSHED_BASALT.get().defaultBlockState()) {
                                    Level.setBlock(placePos, CosmosBlocks.BASALT_IRON_ORE.get().defaultBlockState(), 2);
                                } else {
                                    Level.setBlock(placePos, Blocks.MAGMA_BLOCK.defaultBlockState(), 2);
                                }
                            } else {
                                Level.setBlock(placePos, thisBubblesBlock, 2);
                            }
                        } else {
                            Level.setBlock(placePos, thisBubblesBlock, 2);
                        }
                    }
                }
            }
        }
        for (int X = -Radius * 2; X <= Radius * 2; X++) {
            for (int Z = -Radius * 2; Z <= Radius * 2; Z++) {
                for (int Y = -Radius * 2; Y <= Radius / 2; Y++) {
                    double dist = Math.sqrt(X * X + Y * Y + Z * Z);
                    BlockPos placePos = surfacePos.offset(X, Y, Z);
                    float FadeRandomness = Random.nextFloat() * Radius;
                    if ((dist >= Radius && dist - FadeRandomness < 4 && Level.getBlockState(placePos) != Blocks.AIR.defaultBlockState())) {
                        Level.setBlock(placePos, thisBubblesBlock, 2);
                    }
                }
            }
        }
        return true;
    }
}