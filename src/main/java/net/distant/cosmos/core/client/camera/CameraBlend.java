package net.distant.cosmos.core.client.camera;

import net.minecraft.Util;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;

import javax.annotation.Nullable;

public final class CameraBlend {

    // blending when the camera target jumps. JUMP_* decides when a change is a jump and DONE_*
    // when the blend is close enough to stop, MAX_JUMP is the distance where we just snap
    private static final float ROTATION_SECONDS = 0.24F;
    private static final float POSITION_SECONDS = 0.24F;
    private static final float MAX_STEP_SECONDS = 0.1F;
    private static final long SAME_FRAME_NANOS = 1000000L;
    private static final long SETTLE_MILLIS = 2000L;
    private static final float JUMP_ANGLE = 18.0F*Mth.DEG_TO_RAD;
    private static final float DONE_ANGLE = 0.3F*Mth.DEG_TO_RAD;
    private static final double JUMP_DISTANCE = 2.5D;
    private static final double DONE_DISTANCE = 0.01D;
    private static final double MAX_JUMP = 64.0D;

    private static final Quaternionf lastOutput = new Quaternionf();
    private static final Quaternionf lastTarget = new Quaternionf();
    private static final Quaternionf remaining = new Quaternionf();
    private static final Quaternionf identity = new Quaternionf();

    private static boolean hasLastRotation;
    private static boolean bridgeRotation;
    private static boolean bridgePosition;
    private static boolean lastMirrored;
    private static boolean rotationBlending;
    private static int rotationKind = -1;
    private static long rotationStep;
    private static long rotationWindowEnd;

    private static Vec3 lastPosition;
    private static Vec3 lastTargetPosition;
    private static Vec3 positionRemaining = Vec3.ZERO;
    private static int positionKind = -1;
    private static long positionStep;
    private static long positionWindowEnd;

    private CameraBlend(){
    }

    @Nullable
    public static Quaternionf rotation(int kind, Quaternionf target, boolean mirrored, boolean passthrough) {
        long now = Util.getMillis();
        long nanos = Util.getNanos();


        if(bridgeRotation && hasLastRotation) {
            bridgeRotation = false;
            anchorRotation(target, nanos);
            rotationWindowEnd = now + SETTLE_MILLIS;
        } else if(rotationKind != -1 && (kind == CameraFrame.KIND_SHIP) != (rotationKind == CameraFrame.KIND_SHIP) && hasLastRotation) {
            anchorRotation(target, nanos);
            rotationWindowEnd = now + SETTLE_MILLIS;
        } else if (hasLastRotation && now < rotationWindowEnd && mirrored == lastMirrored
                && angleBetween(lastTarget, target) > JUMP_ANGLE) {
            anchorRotation(target, nanos);
        }

        rotationKind = kind;
        lastTarget.set(target);
        lastMirrored = mirrored;

        Quaternionf blended = target;

        if (rotationBlending) {
            stepRotation(nanos);

            if (rotationBlending){
                blended = new Quaternionf(target).mul(remaining).normalize();
            }
        }

        lastOutput.set(blended);
        hasLastRotation = true;
        return rotationBlending || !passthrough ? blended : null;
    }

    public static boolean isRotationBlending() {
        return rotationBlending;
    }

    public static Vec3 position(int kind, Vec3 target) {
        long now = Util.getMillis();
        long nanos = Util.getNanos();

        if (bridgePosition && lastPosition != null) {
            bridgePosition = false;
            anchorPosition(target, nanos);
            positionWindowEnd = now+SETTLE_MILLIS;
        } else if(positionKind != -1 && (kind == CameraFrame.KIND_SHIP) != (positionKind == CameraFrame.KIND_SHIP) && lastPosition != null) {
            anchorPosition(target, nanos);
            positionWindowEnd = now + SETTLE_MILLIS;
        } else if (kind != CameraFrame.KIND_SHIP && lastTargetPosition != null && now < positionWindowEnd
                && target.distanceTo(lastTargetPosition) > JUMP_DISTANCE) {
            anchorPosition(target, nanos);
        }

        positionKind = kind;
        lastTargetPosition = target;
        Vec3 blended = target;

        if (positionRemaining != Vec3.ZERO){
            stepPosition(nanos);

            if (positionRemaining != Vec3.ZERO) {
                blended = target.add(positionRemaining);
            }
        }

        lastPosition = blended;
        return blended;
    }

    public static void bridge() {
        bridgeRotation = true;
        bridgePosition = true;
    }

    public static void reset() {
        hasLastRotation = false;
        bridgeRotation = false;
        bridgePosition=false;
        rotationBlending = false;
        rotationKind = -1;
        rotationWindowEnd = 0L;
        lastPosition = null;
        lastTargetPosition = null;
        positionRemaining = Vec3.ZERO;
        positionKind = -1;
        positionWindowEnd = 0L;
    }

    private static void stepRotation(long nanos) {
        long elapsed = nanos - rotationStep;

        if (elapsed < SAME_FRAME_NANOS){
            return;
        }

        rotationStep = nanos;
        float seconds = Math.min(elapsed / 1.0E9F, MAX_STEP_SECONDS);
        remaining.slerp(identity, 1.0F-(float) Math.exp(-seconds / ROTATION_SECONDS)).normalize();

        if (angleBetween(remaining, identity) < DONE_ANGLE) {
            rotationBlending = false;
        }
    }

    private static void stepPosition(long nanos) {
        long elapsed = nanos - positionStep;

        if (elapsed < SAME_FRAME_NANOS) {
            return;
        }

        positionStep = nanos;
        float seconds = Math.min(elapsed / 1.0E9F, MAX_STEP_SECONDS);
        positionRemaining = positionRemaining.scale(Math.exp(-seconds / POSITION_SECONDS));

        if(positionRemaining.length() < DONE_DISTANCE) {
            positionRemaining = Vec3.ZERO;
        }
    }

    private static void anchorRotation(Quaternionf target, long nanos) {
        remaining.set(target).invert().mul(lastOutput).normalize();
        rotationStep = nanos;
        rotationBlending = angleBetween(remaining, identity) > DONE_ANGLE;
    }

    private static void anchorPosition(Vec3 target, long nanos) {
        Vec3 difference = lastPosition.subtract(target);

        if (difference.length() < MAX_JUMP && difference.length() > DONE_DISTANCE) {
            positionRemaining = difference;
            positionStep = nanos;
        }else {
            positionRemaining = Vec3.ZERO;
        }
    }

    private static float angleBetween(Quaternionf first, Quaternionf second) {
        float dotProduct = first.x * second.x + first.y * second.y + first.z * second.z + first.w * second.w;
        return 2.0F * (float) Math.acos(Math.min(1.0F, Math.abs(dotProduct)));
    }
}
