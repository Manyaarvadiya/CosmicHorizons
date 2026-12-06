package net.distant.cosmos.core.physics;

import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

public final class BounceMotion {

    // spin kicks and settle thresholds, restitution itself lives in BallConstants
    private static final double GROUND_SPIN_KICK = 8.0;
    private static final double WALL_SPIN_KICK = 12.0;
    private static final double SETTLE_SPEED = 0.003;
    private static final double MIN_SETTLE_GRAVITY = 0.1;
    private static final int SETTLE_DELAY_TICKS = 3;
    private static final double MIN_FRICTION = 0.50;
    private static final double MAX_FRICTION = 0.995;
    private static final double AIR_BUMP_FACTOR = 0.5;
    private static final double WALL_SPEED_LOSS = 0.4;
    private static final double MIN_HOP_FACTOR = 0.5;
    private static final double VANILLA_SLIPPERINESS = 0.6;
    private static final double MAX_GRIP = 1.5;
    // private static final double FLOOR_PROBE_DEPTH = 0.4;
    private static final double FLOOR_PROBE_DEPTH = 0.5000001;


    // called every tick the item is resting on the ground, the grenade uses it to know when to start floating
    public interface RestListener {

        void onRest(ItemEntity restingBallEntity, BallPhysics ballPhysics);
    }

    private static final RestListener NO_LISTENER = (entity, physics) -> {};

    private final ItemEntity ballEntity;
    private final BallPhysics ballPhysics;
    private final Level currentLevel;
    private final RestListener restListener;
    private final double gravityScale;
    private final double minBounceSpeed;
    private final boolean onGround;

    private double velocityX;
    private double velocityY;
    private double velocityZ;
    private boolean hadImpact;

    // one instance per tick, it only holds this ticks state (velocity copy, gravity scale etc)
    private BounceMotion(ItemEntity ballEntity, BallPhysics ballPhysics, Level currentLevel, RestListener restListener) {
        this.ballEntity = ballEntity;
        this.ballPhysics = ballPhysics;
        this.currentLevel = currentLevel;
        this.restListener = restListener;
        this.gravityScale = BallGravity.scaleFor(ballEntity);
        this.minBounceSpeed = BallGravity.minImpactSpeed(gravityScale);
        this.onGround = ballEntity.onGround();

        Vec3 velocity = ballEntity.getDeltaMovement();
        this.velocityX = velocity.x;
        this.velocityY = velocity.y;
        this.velocityZ = velocity.z;
    }

    public static void tick(ItemEntity thrownBall, BallPhysics ballPhysics, Level currentLevel) {
        tick(thrownBall, ballPhysics, currentLevel, NO_LISTENER);
    }

    // entry point. free flight = nothing to do but remember the speed and roll
    // anything else (ground or a collision) goes through the bounce logic
    public static void tick(ItemEntity thrownBall, BallPhysics ballPhysics, Level currentLevel, RestListener restListener) {
        if(isFreeFlight(thrownBall)){
            flyFreely(thrownBall, ballPhysics);
            return;
        }

        new BounceMotion(thrownBall, ballPhysics, currentLevel, restListener).run();
    }

    private static boolean isFreeFlight(ItemEntity ball) {
        return !ball.onGround() && !ball.horizontalCollision && !ball.verticalCollision;
    }

    private static void flyFreely(ItemEntity thrownBall, BallPhysics ballPhysics) {
        Vec3 velocity = thrownBall.getDeltaMovement();
        ballPhysics.remember(velocity.x, velocity.y, velocity.z);
        ballPhysics.restTicks = 0;
        ballPhysics.tickRotation(false, velocity.x, velocity.z);
    }

    // order matters: land / rest / ceiling first, then the walls, then write everything back
    private void run() {
        if (landed()) {
            landOnGround();
        } else if(onGround){
            restOnGround();
        } else {
            bumpInAir();
        }

        bounceOffWallX();
        bounceOffWallZ();

        ballPhysics.remember(velocityX, velocityY, velocityZ);
        ballEntity.setDeltaMovement(velocityX, velocityY, velocityZ);
        if (hadImpact && !currentLevel.isClientSide()) EntitySync.push(ballEntity);
        ballPhysics.tickRotation(onGround, velocityX, velocityZ);
    }

    // was falling fast last tick and is on the ground now
    private boolean landed() {
        return onGround && ballPhysics.lastVy < -minBounceSpeed;
    }

    // bounce speed = last fall speed * restitution. too small = no hop at all (it will rest)
    // then kicks some spin from the horizontal speed and a random yaw so it doesnt look robotic
    private void landOnGround() {
        double bounceSpeed = -ballPhysics.lastVy * BallConstants.BOUNCE_RESTITUTION;
        velocityY = bounceSpeed > minBounceSpeed * MIN_HOP_FACTOR ? bounceSpeed : 0.0;

        double horizontalSpeed = Math.sqrt(velocityX * velocityX + velocityZ * velocityZ);
        float spinKick = (float) (horizontalSpeed * GROUND_SPIN_KICK * gravityScale);
        ballPhysics.angVelX += (float) (velocityZ*spinKick);
        ballPhysics.angVelZ -= (float) (velocityX * spinKick);
        ballPhysics.angVelY += (float) (Math.random() * 3 - 1.5);
        ballPhysics.restTicks = 0;
        hadImpact = true;

        PhysicsSounds.groundBounce(currentLevel, ballEntity, gravityScale);
    }

    // lying on the ground: no vertical speed, count rest ticks, after a few ticks tiny speeds snap to 0 so it actually stops, then friction
    private void restOnGround() {
        velocityY = 0.0;
        ballPhysics.restTicks++;

        double settleSpeed = SETTLE_SPEED * Math.max(MIN_SETTLE_GRAVITY, gravityScale);
        if (ballPhysics.restTicks > SETTLE_DELAY_TICKS) {
            if (Math.abs(velocityX) < settleSpeed) velocityX = 0.0;
            if (Math.abs(velocityZ) < settleSpeed) velocityZ = 0.0;
        }

        restListener.onRest(ballEntity, ballPhysics);
        double friction = groundFriction();
        // system.out.println("fric " + friction);
        velocityX *= friction;
        velocityZ *= friction;
    }

    // looks at the block below: ice is slippery, normal blocks have grip 1. grip = (1 - slip) / (1 - 0.6) because 0.6 is vanilla default
    // low gravity = less friction too
    private double groundFriction() {
        BlockPos blockBelow = BlockPos.containing(ballEntity.getX(), ballEntity.getBoundingBox().minY - FLOOR_PROBE_DEPTH, ballEntity.getZ());
        float slipperiness = currentLevel.getBlockState(blockBelow).getBlock().getFriction();

        double grip = Mth.clamp((1.0 - slipperiness) / (1.0 - VANILLA_SLIPPERINESS), 0.0, MAX_GRIP);
        double friction = 1.0 - (1.0 - BallConstants.GROUND_FRICTION) * gravityScale * grip;
        return Mth.clamp(friction, MIN_FRICTION, MAX_FRICTION);
    }

    // hit a ceiling while going up, flips the speed at half restitution
    private void bumpInAir() {
        ballPhysics.restTicks = 0;

        if (ballEntity.verticalCollision && ballPhysics.lastVy > minBounceSpeed) {
            velocityY = -ballPhysics.lastVy * BallConstants.BOUNCE_RESTITUTION * AIR_BUMP_FACTOR;
            hadImpact = true;
            PhysicsSounds.airBump(currentLevel, ballEntity, gravityScale);
        }
    }

    // same idea for x and z, only counts as a wall hit if it really lost most of its speed (hitWall)
    private void bounceOffWallX() {
        if (!hitWall(ballPhysics.lastVx, velocityX)) return;


        velocityX = -ballPhysics.lastVx * BallConstants.WALL_RESTITUTION;
        ballPhysics.angVelZ += (float) (ballPhysics.lastVx*WALL_SPIN_KICK);
        ballPhysics.angVelY += (float) (Math.random() * 4 - 2);
        hadImpact = true;
        PhysicsSounds.wallHit(currentLevel, ballEntity);
    }

    private void bounceOffWallZ() {
        if(!hitWall(ballPhysics.lastVz, velocityZ)) return;

        velocityZ = -ballPhysics.lastVz * BallConstants.WALL_RESTITUTION;
        ballPhysics.angVelX += (float) (ballPhysics.lastVz * WALL_SPIN_KICK);
        ballPhysics.angVelY += (float) (Math.random() * 4-2);
        hadImpact = true;
        PhysicsSounds.wallHit(currentLevel, ballEntity);
    }

    // horizontalCollision alone isnt enough (sliding along a wall counts), speed has to drop under 40% of last tick
    private boolean hitWall(double lastSpeed, double speed) {
        if (!ballEntity.horizontalCollision) return false;

        return Math.abs(lastSpeed) > minBounceSpeed && Math.abs(speed) < Math.abs(lastSpeed) * WALL_SPEED_LOSS;
    }
}