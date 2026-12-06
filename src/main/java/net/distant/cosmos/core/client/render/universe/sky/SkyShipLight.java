package net.distant.cosmos.core.client.render.universe.sky;

import org.joml.Vector3f;


public final class SkyShipLight {


    // quarter of a second, same idea as SkySun
    private static final long FRESH_NANOS = 250000000L;
    private static final Vector3f DIRECTION = new Vector3f(0.0F, 1.0F, 0.0F);

    private static long lastSetNanos;
    private SkyShipLight(){
    }
    public static void set(Vector3f shipLightDirection) {
        DIRECTION.set(shipLightDirection);
        lastSetNanos = System.nanoTime();
    }
    public static boolean fresh() {
        return lastSetNanos != 0L && System.nanoTime() - lastSetNanos < FRESH_NANOS;
    }

    public static Vector3f toward() {
        return DIRECTION;
    }
}
