package net.distant.cosmos.api.universe.render.cull;

import org.joml.FrustumIntersection;
import org.joml.Matrix4f;
import org.joml.Vector3f;

public class FrustumCuller {

    private final FrustumIntersection frustum = new FrustumIntersection();
    private final Matrix4f clip = new Matrix4f();

    public void update(Matrix4f projection, Matrix4f view){
        frustum.set(clip.set(projection).mul(view));
    }

    // sphere test, true if any part of it is in view
    public boolean isVisible(Vector3f sphereCenter, float radius){
        return frustum.intersectSphere(sphereCenter.x(), sphereCenter.y(), sphereCenter.z(), radius) <0;
    }
}
