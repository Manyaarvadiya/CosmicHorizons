package net.distant.cosmos.core.physics.grenade;

import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.item.FallingBlockEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

final class SuckedBlocks {

    // tag on the flying block entities so EntityPuller leaves them alone
    static final String TAG = "cosmos_sucked_block";

    private static final double CENTER_OFFSET = 0.49;

    // one flying block. orbiter = was picked to orbit, canOrbit = hasnt orbited yet. awayX..Z / sideX..Z = the two axes of the orbit plane
    private static final class Flight {

        private final FallingBlockEntity block;
        private final boolean orbiter;
        private boolean canOrbit;
        private boolean orbiting;
        private int speedRampAge;
        private int ticksSinceLaunch;
        private int orbitTicks;
        private int orbitLength;
        private double angle;
        private double angularSpeed;
        private double awayX;
        private double awayY;
        private double awayZ;
        private double sideX;
        private double sideY;
        private double sideZ;

        private Flight(FallingBlockEntity block, int speedRampAge, boolean orbiter) {
            this.block=block;
            this.speedRampAge = speedRampAge;
            this.orbiter = orbiter;
            this.canOrbit = orbiter;
        }
    }

    private final List<Flight> flights = new ArrayList<>();
    private int orbiterCount;

    private double centerX;
    private double centerY;
    private double centerZ;
    private float holeScale;
    private double horizonRadius;
    private double orbitRadius;

    boolean isFull(int maxFlying) {
        return flights.size() >= maxFlying;
    }

    boolean isEmpty() {
        return flights.isEmpty();
    }

    // turns a removed block into a flying FallingBlockEntity. only far ones may become orbiters, capped and random
    void launch(Level level, BlockPos blockPosition, BlockState blockState, boolean mayOrbit) {
        boolean orbiter = mayOrbit
                && orbiterCount < GrenadeSettings.MAX_ORBITING_BLOCKS
                && level.getRandom().nextFloat() < GrenadeSettings.ORBIT_CHANCE;
        spawn(level, blockPosition, blockState, 0, orbiter);
    }

    void launchFinale(Level level, BlockPos blockPosition, BlockState blockState, int headStart) {
        spawn(level, blockPosition, blockState, headStart, false);
    }

    // moves every flying block one tick. finished ones get swap-removed (last one moves into the hole in the list) so its O(1), thats why the loop goes backwards
    void steer(Vec3 center, float scale) {
        centerX = center.x;
        centerY = center.y;
        centerZ = center.z;
        this.holeScale = scale;
        horizonRadius = BlackholeRadius.horizon(scale);
        orbitRadius = BlackholeRadius.orbit(scale);
        for (int i = flights.size() - 1; i >= 0; i--) {
            Flight flight = flights.get(i);
            if (fly(flight)) continue;


            if (flight.orbiter) orbiterCount--;
            int last = flights.size() - 1;
            Flight tail = flights.remove(last);
            if (i < last) flights.set(i, tail);
        }
    }
    void discardAll() {
        for (Flight flight : flights) flight.block.discard();
        flights.clear();
        orbiterCount = 0;
    }

    // no physics, no gravity, no drops: we move it ourselves
    private void spawn(Level level, BlockPos blockPosition, BlockState blockState, int headStart, boolean orbiter) {
        FallingBlockEntity block = FallingBlockEntity.fall(level, blockPosition, blockState);
        block.dropItem = false;
        block.noPhysics = true;
        block.setNoGravity(true);
        block.addTag(TAG);

        if (orbiter) orbiterCount++;
        flights.add(new Flight(block, headStart, orbiter));
    }

    // speed = start + age * gain + a pull term that grows near the hole, clamped. dies when the next step would be inside the horizon
    private boolean fly(Flight flight) {
        FallingBlockEntity block = flight.block;
        if (block.isRemoved()) return false;

        flight.ticksSinceLaunch++;
        if(flight.orbiting) return orbit(flight);

        double towardHoleX = centerX - block.getX();
        double towardHoleY = centerY - (block.getY() + CENTER_OFFSET);
        double towardHoleZ = centerZ - block.getZ();
        double distance = Math.sqrt(towardHoleX * towardHoleX + towardHoleY * towardHoleY + towardHoleZ * towardHoleZ);

        if (flight.canOrbit && holeScale >= GrenadeSettings.ORBIT_END_SCALE && distance <= orbitRadius) {
            beginOrbit(flight, towardHoleX, towardHoleY, towardHoleZ, distance);
            return orbit(flight);
        }
        flight.speedRampAge++;
        double speed = Mth.clamp(
                GrenadeSettings.BLOCK_START_SPEED
                        + flight.speedRampAge * GrenadeSettings.BLOCK_SPEED_GAIN
                        + GrenadeSettings.BLOCK_PULL / (distance+1.0),
                GrenadeSettings.BLOCK_START_SPEED,
                GrenadeSettings.BLOCK_MAX_SPEED);

        if (distance - speed <= horizonRadius) {
            block.discard();
            return false;
        }

        double speedScale = speed / distance;
        block.setDeltaMovement(towardHoleX*speedScale, towardHoleY * speedScale, towardHoleZ * speedScale);
        sync(flight);
        return true;
    }

    // picks orbit length and speed randomly, axis away = direction away from the hole, side = random perpendicular
    private void beginOrbit(Flight flight, double towardHoleX, double towardHoleY, double towardHoleZ, double distance) {
        RandomSource random = flight.block.level().getRandom();

        flight.canOrbit = false;
        flight.orbiting = true;
        flight.block.setSilent(true);
        flight.orbitTicks = 0;
        flight.orbitLength = GrenadeSettings.ORBIT_MIN_TICKS + random.nextInt(GrenadeSettings.ORBIT_EXTRA_TICKS + 1);
        flight.angle = 0.0;
        flight.angularSpeed = GrenadeSettings.ORBIT_ANGULAR_SPEED * (0.8 + random.nextDouble()*0.4);

        flight.awayX = -towardHoleX / distance;
        flight.awayY = -towardHoleY / distance;
        flight.awayZ = -towardHoleZ / distance;
        pickPerpendicular(flight, random);
    }

    // circles around the hole in the plane made by away and side. when the time is up (or the hole got small) it drops back into normal flying with a head start
    private boolean orbit(Flight flight) {
        FallingBlockEntity block = flight.block;

        flight.orbitTicks++;
        if (flight.orbitTicks > flight.orbitLength || holeScale < GrenadeSettings.ORBIT_END_SCALE) {
            flight.orbiting = false;
            block.setSilent(false);
            flight.speedRampAge = GrenadeSettings.ORBIT_EXIT_AGE;
            return true;
        }

        flight.angle += flight.angularSpeed;
        double along = Math.cos(flight.angle) * orbitRadius;
        double across = Math.sin(flight.angle) * orbitRadius;

        double targetX = centerX + flight.awayX * along + flight.sideX * across;
        double targetY = centerY + flight.awayY * along + flight.sideY * across;
        double targetZ = centerZ + flight.awayZ * along + flight.sideZ*across;

        block.setDeltaMovement(
                targetX - block.getX(),
                targetY - (block.getY() + CENTER_OFFSET),
                targetZ - block.getZ());
        sync(flight);
        return true;
    }

    // only mark for a network update every few ticks, otherwise 90 blocks spam packets
    private static void sync(Flight flight){
        if ((flight.ticksSinceLaunch - 1) % GrenadeSettings.BLOCK_SYNC_INTERVAL == 0) flight.block.hasImpulse = true;
    }

    // cross product of away with a random vector gives something perpendicular to it. if the random vector was almost parallel use y or x instead
    private static void pickPerpendicular(Flight flight, RandomSource random) {
        double lengthSq = crossWith(flight, random.nextDouble() - 0.5, random.nextDouble() - 0.5, random.nextDouble() - 0.5);

        if (lengthSq < 1e-4) {
            lengthSq = Math.abs(flight.awayY) < 0.9 ? crossWith(flight, 0, 1, 0) : crossWith(flight, 1, 0, 0);
        }

        double invLen = 1.0 / Math.sqrt(lengthSq);
        flight.sideX *= invLen;
        flight.sideY *= invLen;
        flight.sideZ *= invLen;
    }

    private static double crossWith(Flight flight, double helperX, double helperY, double helperZ) {
        flight.sideX = flight.awayY * helperZ - flight.awayZ * helperY;
        flight.sideY=flight.awayZ * helperX - flight.awayX * helperZ;
        flight.sideZ = flight.awayX*helperY - flight.awayY * helperX;
        return flight.sideX * flight.sideX + flight.sideY * flight.sideY+flight.sideZ*flight.sideZ;
    }
}