package net.distant.cosmos.core.client.body;

import net.distant.cosmos.core.suit.SpaceSuitGeometry;
import net.distant.cosmos.core.capability.suit.SpaceSuitMovementProvider;
import net.distant.cosmos.core.client.input.suit.SpaceSuitInputState;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import org.joml.Quaternionf;
import org.joml.Vector3f;

public class SpaceSuitBodyControl {
    // all the rates are per tick and get converted with 1 - (1 - rate)^frameTime so they feel the same at any fps
    private static final float BODY_SMOOTHING = 0.3F;

    private static final float LEVEL_RATE = 0.12F;

    private static final float PITCH_BAKE_RATE = 0.2F;
    private static final float PITCH_BAKE_EPSILON = 0.05F;

    private static final float RELEASE_RATE = 0.18F;
    private static final float RELEASE_EPSILON = 0.99998F;

    private static final float PRONE_RATE = 0.2F;
    private static final float PRONE_EPSILON = 0.002F;

    public static void steerBody(Player player) {
        if(SpaceSuitInputState.isStabilizing() && !SpaceSuitInputState.isSwimming()) {
            levelBody(player);
        }
    }
    // stabilize: swing the target rotation back upright, keeping only the heading (yaw). slerp by LEVEL_RATE each tick
    // if forward points almost straight up/down theres no heading so skip
    private static void levelBody(Player player){
        player.getCapability(SpaceSuitMovementProvider.CAPABILITY).ifPresent(suitCap -> {
            Vector3f forward = new Vector3f(0.0F, 0.0F, 1.0F).rotate(suitCap.getTargetRot());

            if (forward.x * forward.x + forward.z * forward.z < 1.0E-4F) return;
            Quaternionf upright = new Quaternionf().rotateY((float) Math.atan2(forward.x, forward.z));
            suitCap.getTargetRot().slerp(upright, LEVEL_RATE).normalize();
        });
    }
    public static void captureBody(Player player) {
        player.getCapability(SpaceSuitMovementProvider.CAPABILITY).ifPresent(suitCap -> suitCap.captureBodyRot());
    }
    public static void smoothBody(Player player, float frameTime){
        float factor = 1.0F-(float) Math.pow(1.0F - BODY_SMOOTHING, frameTime);

        player.getCapability(SpaceSuitMovementProvider.CAPABILITY).ifPresent(suitCap -> {
            suitCap.setLive(true);
            suitCap.setReleasing(false);
            suitCap.smoothBodyRot(factor);
        });
    }
    public static void recordLook(Player player, float yawDegrees, float pitchDegrees) {
        player.getCapability(SpaceSuitMovementProvider.CAPABILITY).ifPresent(suitCap -> suitCap.addLook(yawDegrees, pitchDegrees));
    }
    // roll around the look axis: build the roll in view space then convert it to the body frame
    public static void rollBody(Player player, float yawDegrees){
        player.getCapability(SpaceSuitMovementProvider.CAPABILITY).ifPresent(suitCap -> {
            Quaternionf look = SpaceSuitGeometry.getLookFrame(player);

            Quaternionf roll = look.mul(new Quaternionf().rotateZ(-yawDegrees*Mth.DEG_TO_RAD), new Quaternionf())
                    .mul(look.invert(new Quaternionf()));
            suitCap.turnBodyRot(SpaceSuitGeometry.toBodyFrame(suitCap, roll));
        });
    }
    // eases the prone angle toward the swimming angle (or back to 0), snaps when its close enough
    public static void smoothProne(Player player, float frameTime){
        float factor = 1.0F - (float) Math.pow(1.0F - PRONE_RATE, frameTime);

        player.getCapability(SpaceSuitMovementProvider.CAPABILITY).ifPresent(suitCap -> {
            float angle = suitCap.getProneAngle();
            float target = suitCap.isSwimming() ? SpaceSuitGeometry.PRONE_ANGLE : 0.0F;
            float error = target - angle;
            if(error == 0.0F) return;
            boolean done = Math.abs(error) < PRONE_EPSILON;
            float step = done ? error : error * factor;

            Quaternionf pose = new Quaternionf().rotateX(step);
            suitCap.bakeBodyRot(pose, pose);
            suitCap.setProneAngle(done ? target : angle+step);
        });
    }
    // moves the camera yaw into the body rotation and zeroes it on the player. all 6 y rots get the same shift or the interpolation jumps
    public static void bakeYaw(Player player) {
        float cameraYawDegrees = player.getYRot();

        if(Math.abs(cameraYawDegrees) < 1.0E-4F) return;
        player.getCapability(SpaceSuitMovementProvider.CAPABILITY).ifPresent(suitCap -> {
            Quaternionf yawDelta = SpaceSuitGeometry.toBodyFrame(suitCap, new Quaternionf().rotateY(-cameraYawDegrees * Mth.DEG_TO_RAD));
            suitCap.bakeBodyRot(yawDelta, yawDelta);
            player.setYRot(player.getYRot() - cameraYawDegrees);
            player.yRotO -= cameraYawDegrees;
            player.yHeadRot -= cameraYawDegrees;

            player.yHeadRotO -= cameraYawDegrees;
            player.yBodyRot -= cameraYawDegrees;
            player.yBodyRotO -= cameraYawDegrees;
        });
    }
    public static void alignBody(Player player, float factor) {
        player.yBodyRot += Mth.wrapDegrees(player.getYRot() - player.yBodyRot) * factor;

        player.yBodyRotO=player.yBodyRot;
        player.yHeadRot = player.getYRot();
        player.yHeadRotO = player.yHeadRot;
    }
    public static void bakeLook(Player player, float frameTime){
        bake(player, 1.0F - (float) Math.pow(1.0F - PITCH_BAKE_RATE, frameTime));
    }
    // same thing for yaw AND a bit of pitch per tick
    private static void bake(Player player, float factor) {
        player.getCapability(SpaceSuitMovementProvider.CAPABILITY).ifPresent(suitCap -> {
            float cameraYawDegrees = player.getYRot();

            float cameraPitchDegrees = player.getXRot();
            float pitchStep = Math.abs(cameraPitchDegrees) < PITCH_BAKE_EPSILON ? cameraPitchDegrees : cameraPitchDegrees * factor;
            Quaternionf yawDelta = new Quaternionf().rotateY(-cameraYawDegrees * Mth.DEG_TO_RAD);
            Quaternionf delta = new Quaternionf(yawDelta).rotateX(pitchStep * Mth.DEG_TO_RAD);
            suitCap.bakeBodyRot(SpaceSuitGeometry.toBodyFrame(suitCap, yawDelta), SpaceSuitGeometry.toBodyFrame(suitCap, delta));
            player.setYRot(player.getYRot() - cameraYawDegrees);

            player.yRotO -= cameraYawDegrees;
            player.yHeadRot -= cameraYawDegrees;
            player.yHeadRotO -= cameraYawDegrees;
            player.yBodyRot -= cameraYawDegrees;
            player.yBodyRotO -= cameraYawDegrees;

            player.setXRot(cameraPitchDegrees - pitchStep);
            player.xRotO -= pitchStep;
        });
    }
    // letting go of flight: put the view rotation back into normal yaw/pitch, and what is left over (residual) gets eased to identity in smoothRelease
    public static void beginRelease(Player player){
        player.getCapability(SpaceSuitMovementProvider.CAPABILITY).ifPresent(suitCap -> {
            if (suitCap.isReleasing()) return;
            Quaternionf residual = alignToView(player);

            suitCap.setSwimming(false);
            suitCap.setProneAngle(0.0F);
            suitCap.setBodyRotImmediate(residual);
            suitCap.setLive(true);
            suitCap.setReleasing(Math.abs(residual.w) < RELEASE_EPSILON);
        });
    }
    private static Quaternionf alignToView(Player player) {
        Quaternionf viewRotation = SpaceSuitGeometry.getViewRotation(player, 1.0F, false);

        Vector3f look = new Vector3f(0.0F, 0.0F, -1.0F).rotate(viewRotation);
        float lookYawDegrees=player.getYRot();
        if(look.x * look.x + look.z * look.z > 1.0E-6F) {
            lookYawDegrees = (float) Math.atan2(-look.x, look.z) * Mth.RAD_TO_DEG;
        }
        float lookPitchDegrees=Mth.clamp((float) -Math.asin(Mth.clamp(look.y, -1.0F, 1.0F))*Mth.RAD_TO_DEG, -90.0F, 90.0F);

        Quaternionf aligned = new Quaternionf()
                .rotateY(Mth.PI - lookYawDegrees * Mth.DEG_TO_RAD)
                .rotateX(-lookPitchDegrees*Mth.DEG_TO_RAD);
        Quaternionf residual = viewRotation.mul(aligned.invert(new Quaternionf())).normalize();
        float yawStep = Mth.wrapDegrees(lookYawDegrees-player.getYRot());

        float pitchStep = lookPitchDegrees - player.getXRot();
        player.setYRot(player.getYRot() + yawStep);
        player.yRotO += yawStep;
        player.yHeadRot += yawStep;
        player.yHeadRotO += yawStep;

        player.yBodyRot += yawStep;
        player.yBodyRotO += yawStep;
        player.setXRot(lookPitchDegrees);
        player.xRotO += pitchStep;
        return residual;
    }
    public static void smoothRelease(Player player, float frameTime){
        float factor = 1.0F - (float) Math.pow(1.0F - RELEASE_RATE, frameTime);

        player.getCapability(SpaceSuitMovementProvider.CAPABILITY).ifPresent(suitCap -> {
            if(!suitCap.isReleasing()) return;
            suitCap.setLive(true);
            suitCap.getBodyRot().slerp(new Quaternionf(), factor).normalize();

            if (Math.abs(suitCap.getBodyRot().w) > RELEASE_EPSILON){
                suitCap.setBodyRotImmediate(new Quaternionf());
                suitCap.setReleasing(false);
            }
        });
    }
}
