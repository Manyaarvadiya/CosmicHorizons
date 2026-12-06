package net.distant.cosmos.core.entity.weather.meteor;

import net.distant.cosmos.core.registry.CosmosParticles;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.protocol.game.ClientboundLevelParticlesPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.BaseFireBlock;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

// particles, sounds and fires of the meteors
final class MeteorEffects {

    private static final double TRAIL_LAG = 3.0;
    private static final double VIEW_RANGE_SQR = 320.0 * 320.0; // only players this close get the particles

    private MeteorEffects() {}

    // only sends the particles to players in range
    static <T extends ParticleOptions> void emit(ServerLevel serverLevel, T particle, Vec3 effectPoint,
                                                 int particleCount, double deltaX, double deltaY, double deltaZ, double speed) {
        // doing the range check by hand, the vanilla particle range is way too small for this
        // sendParticles(player, ...) builds a new packet for every player, this builds one and hands it to all of them
        ClientboundLevelParticlesPacket packet = null;
        for (ServerPlayer player : serverLevel.players()) {
            if (player.distanceToSqr(effectPoint) > VIEW_RANGE_SQR) continue;
            if (packet == null) packet = new ClientboundLevelParticlesPacket(particle, true, effectPoint.x, effectPoint.y, effectPoint.z, (float) deltaX, (float) deltaY, (float) deltaZ, (float) speed, particleCount);
            player.connection.send(packet);
        }
    }

    static void trail(ServerLevel serverLevel, Vec3 segmentStart, Vec3 segmentEnd, boolean atmosphere, int tier) {
        RandomSource random = serverLevel.getRandom();
        Vec3 delta = segmentEnd.subtract(segmentStart);
        int steps = Math.max(1, (int) Math.ceil(delta.length() / 3.0));
        double spread  = 0.3 + tier * 0.25;
        Vec3 lag = delta.normalize().scale(TRAIL_LAG);

        // smoke
        for(int i = 0; i < steps; i++) {
            Vec3 effectPoint = segmentStart.add(delta.scale((i + random.nextDouble()) / steps)).subtract(lag);
            emit(serverLevel, CosmosParticles.METEOR_SMOKE.get(), effectPoint, tier > 1 ? 2 : 1, spread, spread, spread, 0.01);
            if (atmosphere) emit(serverLevel, CosmosParticles.METEOR_FIRE.get(), effectPoint, 1, spread * 0.5, spread * 0.5, spread * 0.5, 0.01);
        }
    }

    static void shardTrail(ServerLevel serverLevel,Vec3 effectPoint, boolean atmosphere) {
        emit(serverLevel, ParticleTypes.SMOKE, effectPoint, 1, 0.1, 0.1, 0.1, 0.01);
        // now there wont be a flame on moon
        if (atmosphere) emit(serverLevel, ParticleTypes.FLAME, effectPoint, 1, 0.1, 0.1, 0.1, 0.01);
    }

    static void impact(ServerLevel serverLevel, Vec3 effectPoint, BlockState ground, int tier, Vec3 heading) {
        BlockState blockState = ground.isAir() ? Blocks.DIRT.defaultBlockState() : ground;
        Vec3 flat = new Vec3(heading.x, 0.0, heading.z).normalize();
        double spread = 0.6+tier*0.6;
        Vec3 impactBase = effectPoint.add(0.0, 0.3, 0.0);

        emit(serverLevel, new BlockParticleOption(ParticleTypes.BLOCK, blockState), impactBase, 16 + tier*8, spread, 0.3, spread, 0.3);
        emit(serverLevel, new BlockParticleOption(ParticleTypes.FALLING_DUST, blockState), impactBase, 6 + tier * 4, spread, 0.4, spread, 0.04);
        double tight = 0.4 + tier*0.25;
        // they will last a bit longer now
        emit(serverLevel, CosmosParticles.METEOR_EMBER.get(), impactBase, 12 + tier*8, tight, 0.2, tight, 0.07);
        emit(serverLevel, CosmosParticles.METEOR_SMOKE.get(), impactBase, 4 + tier * 3, spread, 0.3, spread, 0.03);
        emit(serverLevel, new BlockParticleOption(ParticleTypes.BLOCK, blockState), impactBase, 0, flat.x, 0.4, flat.z, 0.6);

        serverLevel.playSound(null, BlockPos.containing(effectPoint), SoundEvents.GENERIC_EXPLODE, SoundSource.AMBIENT, 2.0f + tier*2.0f, 0.55f);
    }


    // tries to set random fires around the center
    static void fires(ServerLevel serverLevel, Vec3 center, int radius, int tries) {
        RandomSource random = serverLevel.getRandom();
        BlockPos origin = BlockPos.containing(center);

        for (int i = 0; i < tries; i++) {
            // offseted it a bit
            BlockPos position = origin.offset(random.nextInt(radius * 2 + 1) - radius, random.nextInt(5) - 2, random.nextInt(radius * 2 + 1) - radius);
            // air check
            if (!serverLevel.isLoaded(position) || !serverLevel.getBlockState(position).isAir()) continue;
            BlockState fire = BaseFireBlock.getState(serverLevel, position);
            if (fire.canSurvive(serverLevel, position)) serverLevel.setBlock(position, fire, 3);
        }
    }
}
