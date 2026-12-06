package net.distant.cosmos.core.physics;

public final class ImpactCheck {

    private static final double WALL_SPEED_LOSS  = 0.15;

    private ImpactCheck() {}

    public static boolean landed(boolean onGround, float lastVerticalSpeed, double minSpeed) {
        return onGround && lastVerticalSpeed < -minSpeed;
    }
    public static boolean hitCeiling(boolean onGround, float lastVerticalSpeed, double verticalSpeed, double minSpeed) {
        return !onGround && lastVerticalSpeed > minSpeed && verticalSpeed <= 0;
    }

    public static boolean hitWall(float lastSpeed,double speed, double minSpeed){
        return Math.abs(lastSpeed) > minSpeed && Math.abs(speed) < Math.abs(lastSpeed) * WALL_SPEED_LOSS;
    }
}
