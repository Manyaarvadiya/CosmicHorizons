package net.distant.cosmos.core.client.input.suit;

public class SpaceSuitInputState {
    private static final float SMOOTHING = 0.2F;
    private static final int JUMP_WINDOW = 7;
    private static float forward;
    private static float left;
    private static float up;
    private static float targetForward;
    private static float targetLeft;
    private static float targetUp;
    private static float pendingYaw;
    private static float pendingPitch;
    private static float rollSpin;
    private static boolean rolling;
    private static boolean boosting;
    private static boolean stabilizing;
    private static boolean swimming;
    private static boolean active;
    private static boolean viewActive;
    private static boolean jumpHeld;
    private static int jumpTimer;

    public static float getForward() { return forward; }

    public static float getLeft(){ return left; }

    public static float getUp(){ return up; }

    public static void setAxes(float forwardInput, float leftInput, float upInput) {
        targetForward = forwardInput;
        targetLeft = leftInput;
        targetUp = upInput;
    }
    public static void tick() {
        forward = approach(forward, targetForward);

        left = approach(left, targetLeft);
        up = approach(up, targetUp);
    }
    private static float approach(float current, float target) {
        float nextSmoothedInput = current + (target - current) * SMOOTHING;
        return Math.abs(target - nextSmoothedInput) < 0.001F ? target : nextSmoothedInput;
    }
    public static boolean pollDoubleJump(boolean down) {
        boolean pressed = down && !jumpHeld;

        jumpHeld = down;

        if (jumpTimer > 0) jumpTimer--;
        if(!pressed) return false;
        if (jumpTimer > 0) {
            jumpTimer = 0;
            return true;
        }
        jumpTimer = JUMP_WINDOW;
        return false;
    }
    public static void addLook(float yawDegrees, float pitchDegrees) {
        pendingYaw += yawDegrees;

        pendingPitch += pitchDegrees;
    }
    public static float takeYaw(float factor) {
        float step = pendingYaw * factor;
        pendingYaw -= step;
        return step;
    }
    public static float takePitch(float factor){
        float step = pendingPitch * factor;
        pendingPitch -= step;
        return step;
    }
    public static void clearLook(){
        pendingYaw = 0.0F;

        pendingPitch = 0.0F;
    }
    public static boolean isIdle() {
        return targetForward == 0.0F && targetLeft == 0.0F && targetUp == 0.0F;
    }
    public static float stepRoll(float input, float decay) {
        rollSpin = rollSpin * decay + input * (1.0F-decay);
        if (Math.abs(rollSpin) < 0.001F) rollSpin = 0.0F;
        return rollSpin;
    }
    public static boolean isRolling() { return rolling; }

    public static void setRolling(boolean rolling) {
        SpaceSuitInputState.rolling = rolling;
    }
    public static boolean isSwimming() { return swimming; }

    public static void setSwimming(boolean swimming) {
        SpaceSuitInputState.swimming = swimming;
    }
    public static boolean isBoosting() { return boosting; }

    public static boolean isStabilizing() { return stabilizing; }

    public static void setModifiers(boolean boosting, boolean stabilizing) {
        SpaceSuitInputState.boosting = boosting;
        SpaceSuitInputState.stabilizing = stabilizing;
    }
    public static boolean wasActive() { return active; }

    public static boolean isViewActive() { return viewActive; }

    public static void setViewActive(boolean viewActive) {
        SpaceSuitInputState.viewActive = viewActive;
    }
    public static void setActive(boolean active) {
        SpaceSuitInputState.active=active;
    }
    public static void reset() {
        forward=0.0F;

        left = 0.0F;
        up = 0.0F;
        targetForward = 0.0F;
        targetLeft = 0.0F;
        targetUp = 0.0F;
        pendingYaw = 0.0F;

        pendingPitch = 0.0F;
        rollSpin = 0.0F;
        rolling = false;
        boosting = false;
        stabilizing = false;

        swimming = false;
        active = false;
        jumpHeld = false;
        jumpTimer = 0;
    }
}
