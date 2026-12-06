package net.distant.cosmos.core.client.render.universe.math;

import org.joml.Matrix4f;
import org.joml.Vector3d;
import org.joml.Vector3f;
import org.joml.Vector4f;

public class ViewSpace {
    public static Vector3f cameraRelative(Vector3f worldPos, Vector3d camPos){
        double relX= (double) worldPos.x() - camPos.x();
        double relY = (double) worldPos.y() - camPos.y();
        double relZ = (double) worldPos.z() - camPos.z();
        return new Vector3f((float) relX, (float) relY, (float) relZ);
    }

    public static Vector3f cameraRelative(Vector3f worldPos, Vector3d camPos, Vector3f dest) {
        double relX = (double)worldPos.x() - camPos.x();
        double relY= (double) worldPos.y() - camPos.y();
        double relZ = (double) worldPos.z() - camPos.z();
        return dest.set((float) relX, (float) relY, (float) relZ);
    }

    public static Vector3f toViewSpace(Vector3f cameraRelativePosition, Matrix4f viewMat) {
        Vector4f homogeneousPoint = new Vector4f(cameraRelativePosition.x(), cameraRelativePosition.y(), cameraRelativePosition.z(), 1.0f);
        viewMat.transform(homogeneousPoint);
        return new Vector3f(homogeneousPoint.x, homogeneousPoint.y, homogeneousPoint.z);
    }

    public static Vector3f toViewSpace(Vector3f cameraRelativePosition, Matrix4f viewMat, Vector4f homogeneousPoint, Vector3f dest){
        homogeneousPoint.set(cameraRelativePosition.x(), cameraRelativePosition.y(),cameraRelativePosition.z(), 1.0f);
        viewMat.transform(homogeneousPoint);
        return dest.set(homogeneousPoint.x, homogeneousPoint.y, homogeneousPoint.z);
    }

    public static Vector3f lightDirWorld(Vector3f lightPos, Vector3f bodyPos, Vector3f dest) {
        return dest.set(lightPos).sub(bodyPos).normalize();
    }

    public static Vector3f lightDirView(Vector3f lightPos, Vector3f bodyPos, Matrix4f viewMat, Vector3f dest) {
        lightDirWorld(lightPos, bodyPos, dest);
        viewMat.transformDirection(dest).normalize();
        return dest;
    }


    // inverse model first (world -> body local), then the view
    public static Vector3f lightDirLocalView(Vector3f lightPos, Vector3f bodyPos, Matrix4f invModel, Matrix4f viewMat, Vector3f dest) {
        lightDirWorld(lightPos, bodyPos, dest);
        invModel.transformDirection(dest).normalize();
        viewMat.transformDirection(dest).normalize();
        return dest;
    }
}
