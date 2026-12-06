package net.distant.cosmos.core.universe;

import net.distant.cosmos.api.universe.collision.CosmosCollision;
import net.distant.cosmos.api.universe.collision.CosmosCollisionHook;
import net.distant.cosmos.api.universe.data.StarScape;
import net.distant.cosmos.api.universe.data.object.Planet;
import net.distant.cosmos.api.universe.render.cull.CullBounds;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.joml.Vector4f;
import javax.annotation.Nullable;

public final class PlanetEntry {
    public static final float ARRIVAL_HEIGHT = 900.0F;
    public static final float ARRIVAL_MARGIN = 75.0F;
    public static final float ARRIVAL_MIN_FRACTION = 0.5F;
    public static final float ARRIVAL_MAX_FRACTION = 0.9F;
    public static final float APPROACH_FACTOR = 1.05F;
    public static final float APPROACH_MAX = 120.0F;
    public static final float ESCAPE_EDGE =0.97F;

    // half squared times 3 is the cube circumsphere, 3.15 leaves a bit of slack
    private static final float CIRCUMSPHERE_FACTOR = 3.15F;

    private PlanetEntry(){
    }
    @Nullable
    public static Planet find(StarScape starScape, Vector3f point, boolean useHook){
        Planet nearest = null;
        float nearestDistSq = Float.MAX_VALUE;


        for (Planet planet : starScape.planets()) {
            if(planet.dimensionId == null) {
                continue;
            }

            float distSq = point.distanceSquared(planet.model.position);
            if(distSq < nearestDistSq){
                nearestDistSq = distSq;
                nearest = planet;
            }
        }

        if (nearest == null){
            return null;
        }

        return inside(nearest, point, useHook) ? nearest : null;
    }

    @Nullable
    public static Planet findApproaching(StarScape starScape, Vector3f point) {
        Planet nearest  = null;
        float nearestDistSq = Float.MAX_VALUE;

        for (Planet planet : starScape.planets()) {
            if(planet.dimensionId == null){
                continue;
            }
            float distSq = point.distanceSquared(planet.model.position);

            if (distSq < nearestDistSq) {
                nearestDistSq = distSq;
                nearest = planet;
            }
        }
        if (nearest == null) {
            return null;
        }

        return approaching(nearest, point) ? nearest : null;
    }

    @Nullable
    public static Planet findNear(StarScape starScape, Vector3f point, float factor) {
        Planet nearest = null;
        float nearestDistSq = Float.MAX_VALUE;
        for(Planet planet : starScape.planets()) {
            if (planet.dimensionId == null){
                continue;
            }

            float distSq = point.distanceSquared(planet.model.position);
            float reach = entryRadius(planet) * factor;

            if (distSq <= reach * reach && distSq < nearestDistSq) {
                nearestDistSq = distSq;
                nearest = planet;
            }
        }
        return nearest;
    }


    @Nullable
    public static Planet findByDimension(StarScape starScape, String dimensionId) {
        for (Planet planet : starScape.planets()) {
            if(dimensionId.equals(planet.dimensionId)){
                return planet;
            }
        }

        return null;
    }

    public static boolean inside(Planet planet, Vector3f point, boolean useHook) {
        float halfExtent = entryRadius(planet);


        if(halfExtent <= 0.0F) {
            return false;
        }

        // the hook lets something else decide whats inside, then our box math is skipped
        if (useHook) {
            CosmosCollisionHook hook = CosmosCollision.entry();

            if (hook != null) return hook.insidePlanet(point,planet.model.position, halfExtent);
        }
        float distSq = point.distanceSquared(planet.model.position);
        // cheap sphere check first, the matrix invert below is the expensive part
        if(distSq > CIRCUMSPHERE_FACTOR * halfExtent * halfExtent) {
            return false;
        }


        Vector4f boxLocal = boxMatrix(planet, halfExtent).invert()
                .transform(new Vector4f(point.x, point.y, point.z, 1.0F));

        return boxLocal.x >= -1.0F && boxLocal.x <= 1.0F
                && boxLocal.y >= -1.0F && boxLocal.y <= 1.0F
                && boxLocal.z >= -1.0F && boxLocal.z <= 1.0F;
    }

    public static boolean approaching(Planet planet, Vector3f point) {
        float reach = approachRadius(planet);

        if (reach <= 0.0F) {
            return false;
        }


        return PlanetFrame.reach(planet, point) <= reach || inside(planet, point, true);
    }

    public static float approachRadius(Planet planet) {
        float entry = entryRadius(planet);
        return entry + Math.min(entry * (APPROACH_FACTOR - 1.0F), APPROACH_MAX);
    }
    // dimension blocks per universe unit
    public static float dimensionScale(Planet planet){
        float span = escapeRadius(planet) - surfaceRadius(planet);
        if(planet.dimensionEscapeRadius <= 0.0F || span <= 1.0F){
            return 1.0F;
        }

        return planet.dimensionEscapeRadius / span;
    }
    public static float arrivalHeight(Planet planet) {
        if(planet.dimensionEscapeRadius <= 0.0F) return ARRIVAL_HEIGHT;

        return Math.max(planet.dimensionEscapeRadius - ARRIVAL_MARGIN, planet.dimensionEscapeRadius*ARRIVAL_MIN_FRACTION);
    }



    public static float escapeRadius(Planet planet) {
        return entryRadius(planet) * ESCAPE_EDGE;
    }

    public static float entryRadius(Planet planet){
        return CullBounds.boundingScale(planet) / 2.0F;
    }
    public static float surfaceRadius(Planet planet){
        return planet.model.scale / 2.0F;
    }

    // how far out the ship counts as landing, arrival height as a fraction of the escape radius
    public static float landingRadius(Planet planet){
        float surface = surfaceRadius(planet);
        float fraction = planet.dimensionEscapeRadius > 0.0F ? arrivalHeight(planet) / planet.dimensionEscapeRadius : ARRIVAL_MAX_FRACTION;

        return surface + Math.max(escapeRadius(planet) - surface, 0.0F) * fraction;
    }
    private static Matrix4f boxMatrix(Planet planet, float half){
        Vector3f planetPosition = planet.model.position;
        Vector3f rot = planet.model.rotation;

        return new Matrix4f()
                .translation(planetPosition.x, planetPosition.y, planetPosition.z)
                // minus signs on y and z are on purpose, matches how the planet gets rendered, dont flip them
                .rotateY((float) Math.toRadians(-rot.y))
                .rotateX((float)Math.toRadians(rot.x))
                .rotateZ((float) Math.toRadians(-rot.z))
                .scale(half);
    }
}
