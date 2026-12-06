package net.distant.cosmos.api.universe.collision;

import net.soul.shade.api.shard.Color;
import org.joml.Matrix4f;
import org.joml.Vector3f;

public interface CosmosCollisionHook {

    // everything defaults to false / null so a hook only overides what it cares about
    default boolean handlesEntry() {
        return false;
    }

    // radius is PlanetEntry.entryRadius, not the surface one
    default boolean insidePlanet(Vector3f point,
                                 Vector3f center,
                                 float radius) {
        return false;
    }

    default boolean cubical() {
        return false;
    }

    default boolean drawEntryBounds(Vector3f position,
                                    float size,
                                    Color color,
                                    Matrix4f viewMat,
                                    Matrix4f projMat){
        return false;
    }
    default boolean handlesRingZone(){
        return false;
    }

    default boolean inRingZone(Vector3f delta,
                               Matrix4f modelMat,
                               float innerRadius,
                               float outerRadius,
                               float sphereRad,
                               float ringHeight){
        return false;
    }

    default String ringShapeNamespace(String renderNamespace){
        return null;
    }
}