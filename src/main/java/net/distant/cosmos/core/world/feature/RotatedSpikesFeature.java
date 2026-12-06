package net.distant.cosmos.core.world.feature;

import com.mojang.serialization.Codec;
import net.distant.cosmos.core.registry.CosmosBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;
import net.minecraft.world.phys.Vec3;

public class RotatedSpikesFeature extends Feature<NoneFeatureConfiguration> {

    public RotatedSpikesFeature(Codec<NoneFeatureConfiguration> codec) {
        super(codec);
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context) {
        LevelAccessor Level = context.level();
        BlockPos Origin = context.origin();
        RandomSource Random = context.random();
        BlockState thisRandomBlock;

        BlockPos surfacePos = Level.getHeightmapPos(Heightmap.Types.WORLD_SURFACE_WG, Origin);

        if (!Level.getBlockState(surfacePos.below()).is(CosmosBlocks.TAGS.MOON_JAGGED_LANDS_SURFACE_BLOCKS)) {
            return false;
        }

        int Height = 13 + Random.nextInt(15);

        double Yaw = Random.nextDouble() * Math.PI * 2;
        double Tilt = Math.toRadians(40 + Random.nextInt(31));

        Vec3 RotationDirection = new Vec3(Math.sin(Tilt) * Math.cos(Yaw), Math.cos(Tilt),Math.sin(Tilt) * Math.sin(Yaw)).normalize();

        double BaseRadius = 3.0 + Random.nextDouble() * 3.0;

        surfacePos = surfacePos.below((int)BaseRadius/2);

        for (int Y = 0; Y < Height; Y++) {
            double Radius = (1.0 - (double)Y / Height) * BaseRadius;
            if (Radius < 0.567) {
                continue;
            }
            int SliceRadius = (int)Math.ceil(Radius);
            Vec3 Center = new Vec3(surfacePos.getX(), surfacePos.getY(), surfacePos.getZ()).add(RotationDirection.scale(Y));
            for (int X = -SliceRadius; X <= SliceRadius; X++) {
                for (int Z = -SliceRadius; Z <= SliceRadius; Z++) {
                    for (int DistanceY = -SliceRadius; DistanceY <= SliceRadius; DistanceY++) {
                        double TotalDistance = Math.sqrt(X*X + Z*Z + DistanceY*DistanceY);

                        if (TotalDistance <= Radius) {
                            BlockPos pos = BlockPos.containing(Center.x + X, Center.y + DistanceY, Center.z + Z);

                            if (Level.getBlockState(pos).canBeReplaced()) {
                                int RandomBlockID = Random.nextInt(2);

                                thisRandomBlock = switch (RandomBlockID) {
                                    case 1 -> CosmosBlocks.LUNAR_RUBBLE.get().defaultBlockState();
                                    default -> CosmosBlocks.LUNAR_STONE.get().defaultBlockState();
                                };

                                Level.setBlock(pos, thisRandomBlock, 2);
                            }
                        }
                    }
                }
            }
        }
        return true;
    }
}
