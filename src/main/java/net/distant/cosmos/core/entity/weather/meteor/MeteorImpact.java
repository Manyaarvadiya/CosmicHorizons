package net.distant.cosmos.core.entity.weather.meteor;

import net.distant.cosmos.core.weather.WeatherMath;
import net.distant.cosmos.core.weather.CosmosStructurePlacer;
import net.distant.cosmos.core.weather.meteor.MeteorType;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.FallingBlockEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

// what a meteor does when it lands - the dent, the buried structure, debris and effects
final class MeteorImpact {

    private static final float HARD_RESISTANCE = 1200f;
    private static final float SCATTER_CHANCE = 0.1f; // chance of no structure being buried
    private static final int CLEAR_FLAGS = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE;
    private static final int STRIKES_PER_TICK = 2;

    private static long strikeTick = Long.MIN_VALUE;
    private static int strikes;

    private MeteorImpact() {}

    // the first STRIKES_PER_TICK meteors that ask in a tick get true, the rest are told to try again next tick
    static boolean claim(ServerLevel serverLevel) {
        long currentGameTime = serverLevel.getGameTime();
        if (currentGameTime != strikeTick) {
            strikeTick = currentGameTime;
            strikes = 0;
        }
        return ++strikes <= STRIKES_PER_TICK;
    }

    @Nullable
    // returns null if nothing is hit or the chunks arent loaded
    static BlockHitResult raycast(ServerLevel serverLevel, Vec3 segmentStart, Vec3 segmentEnd, Entity flyingEntity) {
        if (!serverLevel.isLoaded(BlockPos.containing(segmentStart)) || !serverLevel.isLoaded(BlockPos.containing(segmentEnd))) return null;
        BlockHitResult hitResult = serverLevel.clip(new ClipContext(segmentStart, segmentEnd, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, flyingEntity));
        return hitResult.getType() == HitResult.Type.BLOCK ? hitResult : null;
    }

    static void strike(ServerLevel serverLevel, BlockHitResult hitResult, MeteorType type, Vec3 heading, boolean atmosphere) {
        RandomSource random = serverLevel.getRandom();
        BlockPos surface = hitResult.getBlockPos();
        Vec3 impactPoint = hitResult.getLocation();
        BlockState ground = serverLevel.getBlockState(surface);
        Vec3 flat = new Vec3(heading.x, 0.0, heading.z).normalize();
        boolean hard = ground.getBlock().getExplosionResistance() >= HARD_RESISTANCE;
        double major = 1.8 + type.tier * 0.9;

        if (!hard){
            dent(serverLevel, surface, impactPoint, type.tier, flat, random);
            if (random.nextFloat() >= SCATTER_CHANCE) {
                BlockPos buried = BlockPos.containing(impactPoint.add(flat.scale(major * 0.45)));
                // bigger tier = buried deeper
                CosmosStructurePlacer.place(serverLevel, buried.above(1 - type.tier), type, flat, random);
            }
        }

        Vec3 center = impactPoint.add(0.0, 0.5, 0.0);
        MeteorShardEntity.debris(serverLevel, center.add(0.0, 0.5, 0.0), shardCount(type.tier, random), flat, atmosphere);
        MeteorEffects.impact(serverLevel, center, ground, type.tier, heading);
        if (atmosphere) MeteorEffects.fires(serverLevel, center, 2 + type.tier * 2, 3 + type.tier * 3);
    }

    // this is very broken
    private static void dent(ServerLevel serverLevel, BlockPos surface, Vec3 impactPoint, int tier, Vec3 flat, RandomSource random) {
        double major = 1.8 + tier * 0.9;
        double minor = 1.0 + tier * 0.5;
        double depth = 0.8+tier*0.25;
        Vec3 center = impactPoint.add(flat.scale(major * 0.2));
        int reach = (int) Math.ceil(major) + 1;
        List<BlockPos> blocks = new ArrayList<>();

        for (BlockPos position : BlockPos.betweenClosed(surface.offset(-reach, -2, -reach), surface.offset(reach, 1, reach))) {
            double deltaX = position.getX() + 0.5 - center.x;
            double deltaZ = position.getZ() + 0.5 - center.z;
            double deltaY = position.getY() + 0.5 - impactPoint.y;
            double along = deltaX * flat.x + deltaZ * flat.z;
            double across = -deltaX * flat.z + deltaZ * flat.x;
            // ellipse around the heading and the far end gets a bit deeper
            double slope = 1.0+Mth.clamp(along / major, -1.0, 1.0) * 0.35;
            double scaled = deltaY / (depth * slope);
            if((along * along) / (major * major)+(across * across) / (minor * minor)+scaled * scaled > 1.0) continue;
            if (serverLevel.isLoaded(position) && isMovable(serverLevel, position, serverLevel.getBlockState(position))) blocks.add(position.immutable());
        }

        // highest first so the stuff on top goes before what it sits on
        blocks.sort(Comparator.<BlockPos>comparingInt(BlockPos::getY).reversed());

        // limited it
        int limit = 4 + tier * 3;
        int flung = 0;
        for (BlockPos position : blocks) {
            BlockState blockState = serverLevel.getBlockState(position);
            double deltaX = position.getX() + 0.5 - impactPoint.x;
            double deltaZ = position.getZ() + 0.5 - impactPoint.z;

            if (flung < limit && random.nextFloat() < 0.6f) {
                launch(serverLevel, position, blockState, deltaX, deltaZ, flat, random);
                flung++;
            } else {
                serverLevel.setBlock(position, Blocks.AIR.defaultBlockState(), CLEAR_FLAGS);
                clearPlant(serverLevel, position.above());
            }
        }
    }

    private static void launch(ServerLevel serverLevel, BlockPos position, BlockState blockState, double deltaX, double deltaZ, Vec3 flat, RandomSource random) {
        FallingBlockEntity block = FallingBlockEntity.fall(serverLevel, position, blockState);
        // now they wont drop the items
        block.dropItem = false;
        double length = WeatherMath.horizontalDistance(deltaX, deltaZ);
        double outX = length > 1.0E-4 ? deltaX / length : random.nextDouble() - 0.5;
        double outZ = length > 1.0E-4 ? deltaZ / length : random.nextDouble() - 0.5;
        double speed = 0.25 + random.nextDouble()*0.55;
        block.setDeltaMovement(
                (outX * 0.5 + flat.x * 0.9 + (random.nextDouble() - 0.5) * 0.3)*speed,
                0.45 + random.nextDouble() * 0.55,
                (outZ * 0.5 + flat.z * 0.9 + (random.nextDouble() - 0.5) * 0.3)*speed);
    }

    private static void clearPlant(ServerLevel serverLevel, BlockPos position) {
        BlockState blockState = serverLevel.getBlockState(position);
        if (blockState.isAir() || !blockState.getFluidState().isEmpty() || !blockState.getCollisionShape(serverLevel, position).isEmpty()) return;
        if (blockState.getDestroySpeed(serverLevel, position) > 0f || blockState.hasBlockEntity()) return;
        serverLevel.setBlock(position, Blocks.AIR.defaultBlockState(), CLEAR_FLAGS);
    }

    private static boolean isMovable(ServerLevel serverLevel, BlockPos position, BlockState blockState){
        // cant move bedrock and fluids now
        return !blockState.isAir()
                && blockState.getFluidState().isEmpty()
                && !blockState.hasBlockEntity()
                && blockState.getDestroySpeed(serverLevel, position) >= 0
                && blockState.getBlock().getExplosionResistance() < HARD_RESISTANCE;
    }

    // bigger tier gives more shards
    private static int shardCount(int tier, RandomSource random) {
        return switch (tier) {
            case 1 -> 1 + random.nextInt(2);
            case 2 -> 3 + random.nextInt(2);
            default -> 5 + random.nextInt(3);
        };
    }
}
