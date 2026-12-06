package net.distant.cosmos.core.physics;

//added friction to give it a better feel as well,
public final class BallConstants {

    // BounceMotion starts from these
    // restitution = how much speed you keep after a hit (1 = perfect bounce)
    public static final float BOUNCE_RESTITUTION = 0.65f;
    // slower than this (before gravity scaling) and it doesnt bounce, it just like slams ig
    public static final float MIN_BOUNCE_SPEED = 0.08f;
    public static final float WALL_RESTITUTION = 0.60f;
    // horizontal speed multiplier per tick while resting on a normal block at normal gravity (BounceMotion.groundFriction changes it for ice and low gravity)
    public static final float GROUND_FRICTION = 0.72f;
    // yaw spin multiplier per tick, on the ground it dies out fast, in the air slower
    public static final float GROUND_SPIN_DRAG = 0.82f;
    public static final float AIR_SPIN_DRAG = 0.96f;
    // visual radius, used to work out how fast it rolls (speed / radius). the grenade doubles it
    public static final float RADIUS = 0.375f;

    private BallConstants() {}
}
