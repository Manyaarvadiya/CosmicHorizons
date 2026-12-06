package net.distant.cosmos.api.universe.render.cull;

import net.distant.cosmos.api.universe.data.Body;
import net.distant.cosmos.api.universe.data.Model;
import net.distant.cosmos.api.universe.data.object.Planet;
import net.distant.cosmos.api.universe.data.object.Ring;

public final class CullBounds {

    private static final float HALF_DIAGONAL = 0.8660254f; // half the diagonal of a unit cube
    public static final float ATMOSPHERE_RATIO = 1.2f; // planets are checked a bit bigger so the atmosphere counts
    private static final float GLOW_RATIO = 2f; // stars and holes get double for the glow
    private static final float RING_RADIUS_RATIO = 0.5f; // ring scale is a diameter

    private CullBounds() {}

    public static float bodyRadius(Body body, Model model) {
        float radius = model.scale*HALF_DIAGONAL;
        if(body instanceof Planet) return radius*ATMOSPHERE_RATIO;
        return radius*GLOW_RATIO;
    }

    public static float boundingScale(Planet planet) {
        return planet.model.scale*ATMOSPHERE_RATIO;
    }

    public static float ringOuter(Ring ring){
        return ring.scale.y * RING_RADIUS_RATIO;
    }
}
