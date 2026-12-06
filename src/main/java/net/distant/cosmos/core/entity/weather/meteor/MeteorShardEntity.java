package net.distant.cosmos.core.entity.weather.meteor;

import net.distant.cosmos.core.registry.CosmosEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.NetworkHooks;

// small debris flying out of an impact
public class MeteorShardEntity extends Entity {

    private static final float GRAVITY = 0.05f;
    private static final int MAX_AGE = 600; // ticks before it gets removed

    private boolean atmosphere; // renders the flame in the trail
    private int ageInTicks;

    public MeteorShardEntity(EntityType<?> entityType, Level currentLevel) {
        super(entityType, currentLevel);
        noCulling = true;
    }

    // throws the shards out in all directions with a push along the meteor heading
    public static void debris(ServerLevel serverLevel, Vec3 center, int shardCount, Vec3 heading, boolean atmosphere) {
        RandomSource random = serverLevel.getRandom();
        Vec3 flat = new Vec3(heading.x, 0.0, heading.z).normalize();
        for (int i = 0; i < shardCount; i++) {
            // made it randomised a bit
            double azimuth = random.nextDouble() * Math.PI*2.0;
            double speed = 0.3 + random.nextDouble()*0.5;
            Vec3 velocity = new Vec3(
                    Math.cos(azimuth)*speed + flat.x * 0.5,
                    0.5 + random.nextDouble() * 0.5,
                    Math.sin(azimuth)*speed+flat.z * 0.5);
            MeteorShardEntity shard = new MeteorShardEntity(CosmosEntities.METEOR_SHARD.get(), serverLevel);
            shard.setPos(center);
            shard.setDeltaMovement(velocity);
            shard.atmosphere = atmosphere;
            serverLevel.addFreshEntity(shard);
        }
    }

    @Override
    public void tick() {
        super.tick();
        if (!(level() instanceof ServerLevel level)) return;

        if (++ageInTicks > MAX_AGE || getY() <= level.getMinBuildHeight()) {
            discard();
            return;
        }

        Vec3 segmentStart = position();
        Vec3 velocity = getDeltaMovement().subtract(0.0, GRAVITY, 0.0);
        Vec3 segmentEnd = segmentStart.add(velocity);
        // now it moves correctly
        setDeltaMovement(velocity);

        BlockHitResult hitResult = MeteorImpact.raycast(level, segmentStart, segmentEnd, this);
        if (hitResult != null) {
            land(level, hitResult);
            return;
        }

        setPos(segmentEnd);
        if (tickCount % 2 == 0) MeteorEffects.shardTrail(level, segmentEnd, atmosphere);
    }

    private void land(ServerLevel serverLevel, BlockHitResult hitResult) {
        Vec3 impactPoint = hitResult.getLocation();
        BlockPos block = hitResult.getBlockPos();
        BlockState blockState = serverLevel.getBlockState(block);
        // air check
        BlockParticleOption particle = new BlockParticleOption(ParticleTypes.BLOCK, blockState.isAir() ? Blocks.DIRT.defaultBlockState() : blockState);
        MeteorEffects.emit(serverLevel, particle, impactPoint, 8, 0.25, 0.15, 0.25, 0.2);
        if (atmosphere && serverLevel.getRandom().nextFloat() < 0.35f) MeteorEffects.fires(serverLevel, impactPoint, 1, 2);
        discard();
    }

    @Override
    protected void defineSynchedData() {}

    @Override
    protected void readAdditionalSaveData(CompoundTag meteorSaveTag) {}

    @Override
    protected void addAdditionalSaveData(CompoundTag meteorSaveTag) {}

    @Override
    public Packet<ClientGamePacketListener> getAddEntityPacket() {
        return NetworkHooks.getEntitySpawningPacket(this);
    }
}
