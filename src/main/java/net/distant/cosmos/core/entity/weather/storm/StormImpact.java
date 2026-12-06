package net.distant.cosmos.core.entity.weather.storm;

import net.distant.cosmos.core.weather.WeatherMath;
import it.unimi.dsi.fastutil.longs.Long2IntMap;
import net.distant.cosmos.core.weather.storm.StormLife;
import net.distant.cosmos.core.weather.storm.StormType;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.FallingBlockEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.vehicle.AbstractMinecart;
import net.minecraft.world.entity.vehicle.Boat;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

// what a storm does to entities and lightning: pulling, hurting, throwing, bolts - all server side.
// ripping up blocks lives in StormRipper
final class StormImpact {

    // everything below is in cores (the core radius) or blocks per tick
    // the swirl ones fight the inward ones, so touch SWIRL_* and INWARD_SPEED together
    // or the storm just flings stuff into orbit forever
    private static final double CRATER = 1.5;
    private static final double EYE = 1.5; // how far out of the core the updraft is felt
    private static final double MAX_SPIN = 1.4;
    private static final double MAX_LIFT = 0.7;
    private static final double SNEAK_RESIST = 0.45;
    private static final double LOOSE_PULL = 1.4; // non living things get pulled harder
    private static final double SHOCK_RANGE = 1.8;
    private static final double HURT_SHARE = 0.8;
    private static final double SWIRL_SPEED = 0.8;
    private static final double SWIRL_LIFT = 0.6; // the swirl gets stronger the higher up things are
    private static final double SWIRL_DECAY = 0.8;
    private static final double INWARD_SPEED = 0.2;
    private static final double ORBIT_MIN = 0.7;
    private static final double ORBIT_SPAN = 0.8; // how wide that ramp up is
    private static final double THROW_SPEED = 0.55;
    private static final double THROW_REACH = 4.0;
    private static final double HURL_SWIRL = 0.8;
    private static final double UPDRAFT = 0.5; // how hard things get lifted
    private static final double LIFT_CEILING = 0.2;
    private static final double BLEND_MIN = 0.06;
    private static final double BLEND_GAIN = 0.3;
    private static final double BLEND_MAX = 0.45;
    private static final double GROUND_KICK = 0.32;
    private static final float PULL_START = 0.6f;
    private static final float PRE_FORCE = 0.35f;
    private static final double PRE_REACH = 0.35; // extra range while the funnel is still coming down
    private static final double FALL_RANGE = 0.6;
    private static final float SAFE_FALL = 12f;
    private static final float REAL_STRIKE = 0.25f;
    private static final float DOUBLE_STRIKE = 0.3f; // chance of a second bolt right after
    private static final int CRATER_PASSES = 5;
    static final int PULL_EVERY = 2;

    private StormImpact() {}

    // damage inside the core, more the closer to the center
    static void hurt(ServerLevel serverLevel, StormType type, Vec3 funnelGroundPoint, StormLife.State stormState) {
        if (type.damage() <= 0f || !stormState.grounded()) return;
        double radius = type.core() * HURT_SHARE;
        AABB hurtBox = new AABB(funnelGroundPoint.x - radius, funnelGroundPoint.y - 2.0, funnelGroundPoint.z - radius, funnelGroundPoint.x + radius, funnelGroundPoint.y + type.height() * 0.4, funnelGroundPoint.z + radius);
        for (LivingEntity victim : serverLevel.getEntitiesOfClass(LivingEntity.class, hurtBox)) {
            if (victim instanceof Player player && (player.isCreative() || player.isSpectator())) continue;
            double deltaX = victim.getX() - funnelGroundPoint.x;
            double deltaZ = victim.getZ() - funnelGroundPoint.z;
            double distance = WeatherMath.horizontalDistance(deltaX, deltaZ);
            if (distance >= radius) continue;
            float closeness = 1f - (float) (distance / radius);
            victim.hurt(serverLevel.damageSources().generic(), type.damage() * (0.4f + 1.2f * closeness));
        }
    }


    // the suction and swirl on everything movable around a funnel
    static void pull(ServerLevel serverLevel, StormType type, Vec3 funnelGroundPoint, StormLife.State stormState) {
        if(type.pull() <= 0f || stormState.reach() < PULL_START) return;
        double lift = stormState.grounded() ? 1.0 : PRE_FORCE + (1.0 - PRE_FORCE) * StormLife.smooth((stormState.reach() - PULL_START) / (StormLife.TOUCHDOWN - PULL_START));
        double range = type.reach() * (1.0 + PRE_REACH * (1.0 - lift));
        double core = type.core();
        double force = type.pull() * stormState.thin() * stormState.fade() * lift;
        double ceiling = type.height() * LIFT_CEILING;
        AABB pullBox = new AABB(funnelGroundPoint.x - range, funnelGroundPoint.y - 2.0, funnelGroundPoint.z - range, funnelGroundPoint.x + range, funnelGroundPoint.y + type.height() * 0.5, funnelGroundPoint.z + range);

        for (Entity pulledEntity : serverLevel.getEntitiesOfClass(Entity.class, pullBox, StormImpact::movable)) {
            double deltaX = funnelGroundPoint.x - pulledEntity.getX();
            double deltaZ = funnelGroundPoint.z - pulledEntity.getZ();
            double distance = WeatherMath.horizontalDistance(deltaX, deltaZ);
            if(distance > range || distance < 1.0E-3) continue;
            double falloff = 1.0 - distance / range;
            double edge = WeatherMath.saturate(falloff * 3.0);
            double resist = pulledEntity.isShiftKeyDown() ? SNEAK_RESIST : 1.0;
            double weight = (pulledEntity instanceof LivingEntity ? 1.0 : LOOSE_PULL) * resist;
            double inwardUnitX = deltaX / distance;
            double inwardUnitZ = deltaZ / distance;

            double peak = distance < core ? distance / core : Math.pow(core / distance, SWIRL_DECAY);
            double near = WeatherMath.saturate(1.0 - distance / (core*EYE));
            double rise  = WeatherMath.saturate(1.0 - (pulledEntity.getY() - funnelGroundPoint.y) / ceiling);
            double altitude = 1.0 - rise;
            double gather = WeatherMath.saturate((distance - core * ORBIT_MIN) / (core * ORBIT_SPAN));
            double tangent = SWIRL_SPEED * force * peak * edge * (1.0 + altitude * SWIRL_LIFT);
            double inward = INWARD_SPEED * force * (0.4 + 0.6 * falloff) * edge * gather * (1.0 - altitude * 0.85);
            double thrown = THROW_SPEED * force * altitude * altitude * WeatherMath.saturate(1.0 - distance / (core * THROW_REACH));
            double radial = inward - thrown;
            double updraft = UPDRAFT * force * (falloff * falloff * 0.4 + near * 0.6) * rise;


            double targetX = inwardUnitX * radial-inwardUnitZ * tangent;
            double targetZ = inwardUnitZ * radial + inwardUnitX * tangent;
            double blend = Math.min(BLEND_MIN + BLEND_GAIN * falloff, BLEND_MAX) * weight;
            // n lerps toward the same target in a row = one lerp of 1 - (1 - b)^n
            blend = 1.0 - Math.pow(1.0 - blend, PULL_EVERY);

            Vec3 velocity = pulledEntity.getDeltaMovement();
            double nextVelocityX = velocity.x + (targetX - velocity.x) * blend;
            double nextVelocityZ = velocity.z + (targetZ - velocity.z) * blend;
            double nextVelocityY = velocity.y < updraft ? velocity.y + (updraft - velocity.y) * blend : velocity.y;
            if (pulledEntity.onGround() && falloff > 0.1) nextVelocityY = Math.max(nextVelocityY, GROUND_KICK * (0.5 + falloff) * resist * lift);

            double speed = WeatherMath.horizontalDistance(nextVelocityX, nextVelocityZ);
            if (speed > MAX_SPIN) {
                nextVelocityX *= MAX_SPIN / speed;
                nextVelocityZ *= MAX_SPIN / speed;
            }


            pulledEntity.setDeltaMovement(nextVelocityX, Math.min(nextVelocityY, MAX_LIFT), nextVelocityZ);
            if (distance < range * FALL_RANGE) pulledEntity.fallDistance = Math.min(pulledEntity.fallDistance, SAFE_FALL);
            pulledEntity.hurtMarked = true;
        }
    }

    // rips a few blocks off the ground every pass
    static void scour(ServerLevel serverLevel, StormType type, Vec3 funnelGroundPoint, StormLife.State stormState, Long2IntMap carved) {
        if (!stormState.grounded() || type.scour() <= 0) return;
        int tries = Math.round(type.scour() * stormState.thin() * stormState.fade());
        StormRipper.strip(serverLevel, type, funnelGroundPoint, type.core(), tries, carved);
    }

    // the big crater and the throw when a funnel first hits the ground
    static void touchdown(ServerLevel serverLevel, StormType type, Vec3 funnelGroundPoint, Long2IntMap carved) {
        serverLevel.playSound(null, BlockPos.containing(funnelGroundPoint), SoundEvents.LIGHTNING_BOLT_THUNDER, SoundSource.WEATHER, 8.0f, 0.55f);
        StormRipper.strip(serverLevel, type, funnelGroundPoint, type.core() * CRATER, type.scour() * CRATER_PASSES, carved);
        hurl(serverLevel, type, funnelGroundPoint);
    }

    // random lightning around the grounded funnels
    static void bolt(ServerLevel serverLevel, StormEntity storm, long time) {
        StormType type = storm.type();
        RandomSource random = serverLevel.getRandom();
        if (type.bolts() <= 0 || random.nextInt(type.bolts()) != 0) return;

        int funnelIndex = random.nextInt(storm.funnelCount());
        if (!storm.funnelState(funnelIndex, time).grounded()) return;

        Vec3 groundedFunnelBase = storm.funnelBase(funnelIndex, 0f);
        strike(serverLevel, random, type, groundedFunnelBase);
        if (random.nextFloat() < DOUBLE_STRIKE) strike(serverLevel, random, type, groundedFunnelBase);
    }

    private static void strike(ServerLevel serverLevel, RandomSource random, StormType type, Vec3 funnelGroundPoint) {
        double angle = random.nextDouble() * Math.PI * 2.0;
        double distance = type.radius()*(0.3 + random.nextDouble() * 1.1);
        int boltBlockX = Mth.floor(funnelGroundPoint.x + Math.cos(angle) * distance);
        int boltBlockZ = Mth.floor(funnelGroundPoint.z + Math.sin(angle) * distance);
        if (!serverLevel.hasChunk(boltBlockX >> 4, boltBlockZ >> 4)) return;

        LightningBolt bolt = EntityType.LIGHTNING_BOLT.create(serverLevel);
        if (bolt == null) return;
        BlockPos ground = serverLevel.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING, new BlockPos(boltBlockX, 0, boltBlockZ));
        boolean griefing = serverLevel.getGameRules().getBoolean(GameRules.RULE_MOBGRIEFING);
        bolt.moveTo(Vec3.atBottomCenterOf(ground));
        bolt.setVisualOnly(!griefing || random.nextFloat() > REAL_STRIKE);
        serverLevel.addFreshEntity(bolt);
    }

    private static boolean movable(Entity candidate) {
        if (candidate.isRemoved() || candidate.isPassenger()) return false;
        if (candidate instanceof Player player) return !player.isCreative() && !player.isSpectator();
        return candidate instanceof LivingEntity || candidate instanceof ItemEntity || candidate instanceof FallingBlockEntity
                || candidate instanceof Boat || candidate instanceof AbstractMinecart;
    }


    private static void hurl(ServerLevel serverLevel, StormType type, Vec3 funnelGroundPoint) {
        double range = type.core() * SHOCK_RANGE;
        AABB throwBox = new AABB(funnelGroundPoint.x - range, funnelGroundPoint.y - 2.0, funnelGroundPoint.z-range, funnelGroundPoint.x + range, funnelGroundPoint.y + type.height() * 0.2, funnelGroundPoint.z + range);

        for (Entity thrownEntity : serverLevel.getEntitiesOfClass(Entity.class, throwBox, StormImpact::movable)) {
            double deltaX = thrownEntity.getX() - funnelGroundPoint.x;
            double deltaZ = thrownEntity.getZ() - funnelGroundPoint.z;
            double distance = WeatherMath.horizontalDistance(deltaX, deltaZ);
            if (distance > range || distance < 1.0E-3) continue;

            double falloff = 1.0 - distance / range;
            double force = (0.4 + falloff) * type.pull();
            Vec3 velocity = thrownEntity.getDeltaMovement();
            double thrownVelocityX = velocity.x + (deltaX * force - deltaZ * force * HURL_SWIRL) / distance;
            double thrownVelocityZ = velocity.z + (deltaZ * force + deltaX * force * HURL_SWIRL) / distance;
            thrownEntity.setDeltaMovement(thrownVelocityX, Math.max(velocity.y, 0.4 + falloff * 0.6), thrownVelocityZ);
            thrownEntity.hurtMarked = true;
        }
    }
}
