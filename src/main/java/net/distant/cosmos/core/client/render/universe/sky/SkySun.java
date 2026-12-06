package net.distant.cosmos.core.client.render.universe.sky;

import org.joml.Vector3f;

public final class SkySun {

    // if set() wasnt called within this long (half a sec) fresh() says no
    private static final long STALE_NANOS = 500_000_000L;

    private static final Vector3f direction = new Vector3f(0f, 1f, 0f);
    private static long stamp;

    private SkySun(){}

    public static void set(Vector3f toward) {
        direction.set(toward);
        stamp = System.nanoTime();
    }

    public static boolean fresh(){
        return stamp != 0L && System.nanoTime() - stamp < STALE_NANOS;
    }

    public static Vector3f toward(){
        return direction;
    }
}
