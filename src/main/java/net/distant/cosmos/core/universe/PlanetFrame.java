package net.distant.cosmos.core.universe;

import net.distant.cosmos.api.universe.collision.CosmosCollision;
import net.distant.cosmos.api.universe.data.object.Planet;
import org.joml.Matrix3f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import javax.annotation.Nullable;

public final class PlanetFrame {

    public static final int NO_FACE=-1;
    private static final float KEEP = 0.9F; // old face stays until another axis is more than ~10% bigger
    private static final float MIN_LENGTH_SQR = 1.0E-6F;

    private PlanetFrame(){}

    public record Face(int axis, int sign) {

        public int index() {
            // 0..5 as +x -x +y -y +z -z
            return axis * 2 + (sign > 0 ? 0 : 1);
        }

        @Nullable
        public static Face of(int faceIndex) {
            if(faceIndex < 0 || faceIndex > 5) return null;
            return new Face(faceIndex / 2, faceIndex % 2 == 0 ? 1 : -1);
        }
    }

    public static boolean cubical() {
        return CosmosCollision.cubical();
    }

    public static Matrix3f rotation(Planet planet) {
        // minus on y and z, same as PlanetEntry.boxMatrix
        Vector3f rot = planet.model.rotation;
        return new Matrix3f()
                .rotateY((float) Math.toRadians(-rot.y))
                .rotateX((float)Math.toRadians(rot.x))
                .rotateZ((float) Math.toRadians(-rot.z));
    }

    public static Vector3f local(Planet planet, Vector3f world) {
        // transpose of a rotation is its inverse, so this goes world -> planet space
        Vector3f delta = new Vector3f(world).sub(planet.model.position);
        return new Matrix3f(rotation(planet)).transpose().transform(delta);
    }

    public static float reach(Planet planet, Vector3f world) {
        if(!cubical()) return world.distance(planet.model.position);
        Vector3f localPosition = local(planet, world);
        // biggest axis insted of the length, every point on a cube face has the same reach
        return Math.max(Math.abs(localPosition.x), Math.max(Math.abs(localPosition.y), Math.abs(localPosition.z)));
    }

    public static Face face(Planet planet, Vector3f world, @Nullable Face previous) {
        Vector3f localPosition = local(planet, world);
        float[] vals = {localPosition.x, localPosition.y, localPosition.z};
        int axis = 0;
        for(int i = 1; i < 3; i++) {
            if (Math.abs(vals[i]) > Math.abs(vals[axis])) axis = i;
        }
        float best = Math.abs(vals[axis]);

        if (previous != null) {
            // how far out along the old face, its kept while still positive and within KEEP of the best axis
            float held = vals[previous.axis()] * previous.sign();
            if (held > 0.0F && held >= best * KEEP) return previous;
        }
        return new Face(axis, vals[axis] >= 0.0F ? 1 : -1);
    }

    public static Vector3f normal(Planet planet, Face cubeFace) {
        Vector3f faceAxisVector = new Vector3f();
        faceAxisVector.setComponent(cubeFace.axis(), cubeFace.sign());
        return rotation(planet).transform(faceAxisVector);
    }

    public static Vector3f normal(Planet planet, Vector3f world, @Nullable Face previous) {
        if (cubical()) return normal(planet, face(planet, world, previous));

        Vector3f radial = new Vector3f(world).sub(planet.model.position);
        if (radial.lengthSquared() < MIN_LENGTH_SQR) return new Vector3f(0.0F, 1.0F, 0.0F);
        return radial.normalize();
    }

    public static Quaternionf alignment(Planet planet, Vector3f world, @Nullable Face cubeFace) {
        if(!cubical()) {
            Vector3f facingNormal = normal(planet, world, null);
            // todo: not sure this and the cubical one below turn the same way
            return new Quaternionf().rotationTo(facingNormal.x, facingNormal.y, facingNormal.z, 0.0F, 1.0F, 0.0F);
        }

        Face resolvedFace = face(planet, world, cubeFace);
        Matrix3f planetRotation = rotation(planet);
        Vector3f faceNormal = normal(planet, resolvedFace);
        Vector3f tan = planetRotation.transform(unit((resolvedFace.axis() + 1) % 3));
        Vector3f bit = new Vector3f(tan).cross(faceNormal);

        // columns are tangent, normal (up), bitangent
        return new Quaternionf().setFromNormalized(new Matrix3f(
                tan.x, faceNormal.x, bit.x,
                tan.y, faceNormal.y, bit.y,
                tan.z, faceNormal.z, bit.z
        )).normalize();
    }


    private static Vector3f unit(int axis) {
        Vector3f vec = new Vector3f();
        vec.setComponent(axis, 1.0F);
        return vec;
    }
}