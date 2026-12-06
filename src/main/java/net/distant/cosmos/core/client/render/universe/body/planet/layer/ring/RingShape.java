package net.distant.cosmos.core.client.render.universe.body.planet.layer.ring;

import net.distant.cosmos.api.universe.collision.CosmosCollision;

public enum RingShape {

    SQUARE,
    ROUND;

    public static RingShape of(String namespace) {
        return CosmosCollision.DEFAULT_RING_NAMESPACE.equals(CosmosCollision.ringShapeNamespace(namespace)) ? SQUARE : ROUND;
    }

    public boolean isRound() {
        return this == ROUND;
    }
}