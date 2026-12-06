package net.distant.cosmos.core.ship.hull;

import org.joml.Vector3f;

// box in model space for a part of a ship hull. ofModel scales the model numbers by the ship scale
public record HullBox(Vector3f center, Vector3f half) {

    public static HullBox ofModel(float centerX, float centerY, float centerZ,
                                  float halfX, float halfY, float halfZ, float scale) {
        return new HullBox(
                new Vector3f(centerX, centerY, centerZ).mul(scale),
                new Vector3f(halfX, halfY, halfZ).mul(scale)
        );
    }
}
