package net.distant.cosmos.core.client.input.ship;

import net.minecraft.util.Mth;

public final class SpaceShipMouse {

    private static final float RECENTER_SPEED=0.2F;
    private static final float RECENTER_DONE = 0.2F;

    private static float pendingYaw;
    private static float pendingPitch;
    private static boolean freeLook;
    private static boolean recentering;

    private SpaceShipMouse() {
    }

    public static void addLook(float yawDegrees, float pitchDegrees) {
        pendingYaw += yawDegrees;
        pendingPitch += pitchDegrees;
    }

    public static float takeYaw() {
        float takenYaw = pendingYaw;
        pendingYaw = 0.0F;
        return takenYaw;
    }

    public static float takePitch() {
        float takenPitch = pendingPitch;
        pendingPitch = 0.0F;
        return takenPitch;
    }

    public static boolean isFreeLook() {
        return freeLook;
    }

    public static void toggleFreeLook() {
        freeLook = !freeLook;
        recentering = !freeLook;
    }


    public static boolean isRecentering() {
        return recentering;
    }

    public static float easeToward(float current){
        float nextSmoothedInput = Mth.wrapDegrees(current) * (1.0F - RECENTER_SPEED);
        if (Math.abs(nextSmoothedInput) < RECENTER_DONE) {
            return 0.0F;
        }
        return nextSmoothedInput;
    }

    public static void finishRecenter(){
        recentering = false;
    }

    public static void reset() {
        pendingYaw = 0.0F;
        pendingPitch = 0.0F;
        freeLook = false;
        recentering = false;
    }
}
