package net.distant.cosmos.core.entity.weather.storm;

import net.distant.cosmos.core.weather.WeatherMath;
import it.unimi.dsi.fastutil.ints.IntOpenHashSet;
import it.unimi.dsi.fastutil.longs.Long2IntMap;
import net.distant.cosmos.core.network.CosmosNetworkHandler;
import net.distant.cosmos.core.network.weather.storm.StormRipPacket;
import net.distant.cosmos.core.weather.storm.StormType;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.item.FallingBlockEntity;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.PacketDistributor;

final class StormRipper {


    private static final double RIP_RANGE = 160.0;
    private static final float FLING_CHANCE = 0.3f; // chance a ripped block is flung instead of deleted
    private static final int FLING_PER_PASS = 3;
    private static final int FLING_LIMIT = 40;
    private static final int CLEAR_FLAGS = Block.UPDATE_ALL | Block.UPDATE_SUPPRESS_DROPS;

    private StormRipper() {}

    static void strip(ServerLevel serverLevel, StormType type, Vec3 funnelGroundPoint, double radius, int tries, Long2IntMap carved) {
        if (!serverLevel.getGameRules().getBoolean(GameRules.RULE_MOBGRIEFING)) return;
        RandomSource random = serverLevel.getRandom();
        AABB area = new AABB(funnelGroundPoint.x - radius * 2.0, funnelGroundPoint.y - 4.0, funnelGroundPoint.z - radius * 2.0, funnelGroundPoint.x + radius * 2.0, funnelGroundPoint.y + 80.0, funnelGroundPoint.z + radius*2.0);
        boolean canFling = serverLevel.getEntitiesOfClass(FallingBlockEntity.class, area).size() < FLING_LIMIT;
        int flung = 0;
        IntOpenHashSet ripped = new IntOpenHashSet();

        for (int i = 0; i < tries; i++) {
            double angle = random.nextDouble() * Math.PI * 2.0;
            // sqrt keeps the tries even over the circle
            double distance = Math.sqrt(random.nextDouble()) * radius;
            // skips more tries toward the edge so the hole fades out
            if (random.nextDouble() < distance / radius * 0.6) continue;

            int columnX = Mth.floor(funnelGroundPoint.x + Math.cos(angle) * distance);
            int columnZ = Mth.floor(funnelGroundPoint.z + Math.sin(angle) * distance);
            if (!serverLevel.hasChunk(columnX >> 4, columnZ >> 4)) continue;

            int top = serverLevel.getHeight(Heightmap.Types.MOTION_BLOCKING, columnX, columnZ) - 1;
            long column = BlockPos.asLong(columnX, 0, columnZ);
            int floor = carved.get(column);
            if (floor == Integer.MIN_VALUE) {
                // first hit on a column decides how deep it can ever be ripped
                floor = top - type.peel() + 1;
                carved.put(column, floor);
            }

            int layers = 1 + random.nextInt(2);
            for (int layer = 0; layer < layers; layer++) {
                BlockPos position = new BlockPos(columnX, top - layer, columnZ);
                if (position.getY() < floor || !rippable(serverLevel, position, type)) break;
                ripped.add(Block.getId(serverLevel.getBlockState(position)));
                if (canFling && flung < FLING_PER_PASS && random.nextFloat() < FLING_CHANCE) {
                    fling(serverLevel, position, funnelGroundPoint);
                    flung++;
                }else{
                    dig(serverLevel, position);
                }
            }
        }
        report(serverLevel, funnelGroundPoint, ripped);
    }

    // tells nearby clients which blocks were ripped so the funnel can pick up their colors
    private static void report(ServerLevel serverLevel, Vec3 funnelGroundPoint, IntOpenHashSet ripped) {
        if (ripped.isEmpty()) return;
        PacketDistributor.TargetPoint point = new PacketDistributor.TargetPoint(funnelGroundPoint.x, funnelGroundPoint.y, funnelGroundPoint.z, RIP_RANGE, serverLevel.dimension());
        CosmosNetworkHandler.INSTANCE.send(PacketDistributor.NEAR.with(() -> point), new StormRipPacket(ripped.toIntArray()));
    }

    private static void fling(ServerLevel serverLevel, BlockPos position, Vec3 funnelGroundPoint) {
        RandomSource random=serverLevel.getRandom();
        BlockState blockState = serverLevel.getBlockState(position);
        FallingBlockEntity block = FallingBlockEntity.fall(serverLevel, position, blockState);
        block.disableDrop();
        block.setHurtsEntities(2.0f, 40);

        double deltaX = position.getX() + 0.5 - funnelGroundPoint.x;
        double deltaZ = position.getZ() + 0.5 - funnelGroundPoint.z;
        double distance=Math.max(WeatherMath.horizontalDistance(deltaX, deltaZ), 1.0);
        double swirl = 0.5 + random.nextDouble() * 0.5;
        double outward = 0.1 + random.nextDouble() * 0.2;
        block.setDeltaMovement(-deltaZ / distance * swirl + deltaX / distance*outward, 0.4 + random.nextDouble() * 0.5, deltaX / distance * swirl + deltaZ / distance * outward);
    }

    private static void dig(ServerLevel serverLevel, BlockPos position) {
        BlockState blockState = serverLevel.getBlockState(position);
        // every packet goes to all players around, so half the digs get twice the particles
        if ((position.getX() + position.getZ() & 1) == 0) serverLevel.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, blockState), position.getX() + 0.5, position.getY() + 1.0, position.getZ() + 0.5, 6, 0.3, 0.2, 0.3, 0.05);
        serverLevel.setBlock(position, Blocks.AIR.defaultBlockState(), CLEAR_FLAGS);
    }

    private static boolean rippable(ServerLevel serverLevel, BlockPos position, StormType type) {
        BlockState blockState = serverLevel.getBlockState(position);
        if (blockState.isAir() || !blockState.getFluidState().isEmpty() || blockState.hasBlockEntity()) return false;
        if (blockState.hasProperty(BlockStateProperties.DOUBLE_BLOCK_HALF) || blockState.is(BlockTags.BASE_STONE_OVERWORLD)) return false;
        float hardness = blockState.getDestroySpeed(serverLevel, position);
        return hardness >= 0f && hardness <= type.rip();
    }
}