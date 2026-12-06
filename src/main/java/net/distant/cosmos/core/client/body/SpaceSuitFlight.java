package net.distant.cosmos.core.client.body;

import net.distant.cosmos.core.suit.SpaceSuitGeometry;
import net.distant.cosmos.core.capability.suit.SpaceSuitMovementCapability;
import net.distant.cosmos.core.capability.suit.SpaceSuitMovementProvider;
import net.distant.cosmos.core.client.input.suit.SpaceSuitInputState;
import net.distant.cosmos.core.suit.collision.SpaceSuitCollision;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;
import org.joml.Vector3f;

public class SpaceSuitFlight {
    private static final float THRUST_ACCEL = 0.012f;

    private static final float LINEAR_DRAG = 0.96f;

    private static final float BOOST_MULTIPLIER = 1.8F;

    private static final float BRAKE_DRAG = 0.82F;

    private static final float IDLE_DRAG = 0.91F;

    private static final double SLIDE_EPSILON = 1.0E-10D;

    private static final double KICK_SPEED = 0.1D;
    private static final double KICK_EPSILON = 1.0E-9D;

    // motion from the end of last tick, used by discardKick
    private static Vec3 carried = Vec3.ZERO;
    // custom zero-g movement for the suit: thrust + drag instead of normal walking physics
    public static void travel(Player player) {
        player.getCapability(SpaceSuitMovementProvider.CAPABILITY).ifPresent(suitCap -> {
            float thrust = SpaceSuitInputState.isBoosting() ? THRUST_ACCEL * BOOST_MULTIPLIER : THRUST_ACCEL;

            // drag is a multiplier per tick: stabilizing brakes hard, idle (no input) drifts down a bit, otherwise just a little drag
            float drag = LINEAR_DRAG;
            if(SpaceSuitInputState.isStabilizing()) {
                drag = BRAKE_DRAG;
            } else if (SpaceSuitInputState.isIdle()) {
                drag = IDLE_DRAG;
            }

            Vector3f thrustVec = getThrust(player, suitCap).mul(thrust);
            Vec3 velocity = discardKick(player.getDeltaMovement());
            Vector3f velVec = new Vector3f((float) velocity.x, (float) velocity.y, (float) velocity.z);
            velVec.add(thrustVec).mul(drag);
            player.setDeltaMovement(velVec.x, velVec.y, velVec.z);

            // push out of blocks before moving, limited so it cant teleport you
            Vec3 depenPush = SpaceSuitBodyResolver.limitPush(SpaceSuitCollision.depenetrate(player, suitCap.isSwimming()));
            if (depenPush.lengthSqr() > 0.0D) {
                player.setPos(player.position().add(depenPush));
            }
            Vec3 wantedMove = player.getDeltaMovement();

            Vec3 origin = player.position();
            player.move(MoverType.SELF,wantedMove);
            Vec3 actuallyMoved = player.position().subtract(origin);

            // move got blocked, so keep the motion that really happened. otherwise you keep building speed into a wall
            if(actuallyMoved.distanceToSqr(wantedMove) > SLIDE_EPSILON){
                player.setDeltaMovement(actuallyMoved);
            }
            carried = player.getDeltaMovement();
            player.fallDistance = 0.0F;
        });
    }
    private static Vec3 discardKick(Vec3 velocity) {
        double kickX = isKick(velocity.x, carried.x) ? carried.x : velocity.x;
        double kickZ = isKick(velocity.z, carried.z) ? carried.z : velocity.z;

        if(kickX == velocity.x && kickZ == velocity.z) return velocity;
        return new Vec3(kickX,velocity.y, kickZ);
    }
    // a "kick" = x or z speed that is exactly 0.1 and wasnt the speed we carried over
    private static boolean isKick(double speedOnOneAxis, double previous) {
        return Math.abs(Math.abs(speedOnOneAxis) - KICK_SPEED) < KICK_EPSILON && Math.abs(speedOnOneAxis - previous) > KICK_EPSILON;
    }
    public static Vector3f getThrust(Player player, SpaceSuitMovementCapability suitMovement) {
        return getThrust(player, suitMovement, SpaceSuitInputState.getForward(), SpaceSuitInputState.getLeft(), SpaceSuitInputState.getUp());
    }
    public static Vector3f getThrust(Player player, SpaceSuitMovementCapability suitMovement, float forwardInput, float leftInput, float upInput){
        float yawRadians = player.getYRot() * Mth.DEG_TO_RAD;

        float sin = Mth.sin(yawRadians);
        float cos = Mth.cos(yawRadians);
        Vector3f thrustVec;

        // swimming = flying like superman, so thrust follows where you look, not just the yaw
        if (SpaceSuitInputState.isSwimming()){
            thrustVec = new Vector3f(-leftInput, upInput, -forwardInput).rotate(SpaceSuitGeometry.getLookFrame(player));
        } else{
            thrustVec = new Vector3f(
                    -sin * forwardInput + cos * leftInput,
                    upInput,
                    cos * forwardInput + sin * leftInput);
        }
        if(thrustVec.lengthSquared() > 1.0F){
            thrustVec.normalize();
        }
        return thrustVec.rotate(SpaceSuitGeometry.getHorizonRot(suitMovement, new Quaternionf(suitMovement.getBodyRot())));
    }
}
