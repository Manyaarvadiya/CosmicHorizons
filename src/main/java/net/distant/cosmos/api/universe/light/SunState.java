package net.distant.cosmos.api.universe.light;

import org.joml.Vector3f;

public final class SunState {

    private final Vector3f sunDirection = new Vector3f(0.0F, 1.0F, 0.0F);
    private final Vector3f sunColor = new Vector3f(1.0F, 1.0F, 1.0F);

    public Vector3f direction() {
        return sunDirection;
    }

    public Vector3f color() {
        return sunColor;
    }
}
