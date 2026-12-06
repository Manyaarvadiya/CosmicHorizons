package net.distant.cosmos.core.client.render.universe.math;

import com.mojang.math.Axis;
import net.soul.shade.api.context.SoulCameraInfo;
import org.joml.Matrix4f;
import org.joml.Vector3d;
import org.joml.Vector3f;
public class ModelMatrices {

    private ModelMatrices() {}

    // order is translate, y rotation, x rotation, z rotation, scale. everything else here copies it
    public static Matrix4f modelMatrix(Vector3f modelPosition, Vector3f rotation, Vector3f scale) {
        return compose(modelPosition.x(), modelPosition.y(), modelPosition.z(), rotation, scale.x(), scale.y(), scale.z());
    }

    public static Matrix4f modelMatrix(Vector3f modelPosition, Vector3f rotation, float scale) {
        return compose(modelPosition.x(), modelPosition.y(), modelPosition.z(), rotation, scale, scale, scale);
    }

    public static Matrix4f cameraTranslatedModelMatrix(Vector3f modelPosition, Vector3f rotation, Vector3f scale, Vector3f camPos) {
        return compose(modelPosition.x() - camPos.x(), modelPosition.y() - camPos.y(), modelPosition.z() - camPos.z(), rotation, scale.x(), scale.y(), scale.z());
    }

    // subtracts in double and only casts after, far away bodies jitter really bad if you do it in float
    public static Matrix4f cameraTranslatedModelMatrix(Vector3f modelPosition, Vector3f rotation, Vector3f scale, Vector3d camPos) {
        double relX = (double) modelPosition.x() - camPos.x();
        double relY = (double) modelPosition.y() - camPos.y();
        double relZ = (double) modelPosition.z() - camPos.z();
        return compose((float) relX, (float) relY, (float) relZ, rotation, scale.x(), scale.y(), scale.z());
    }

    private static Matrix4f compose(float translateX, float translateY, float translateZ, Vector3f rotation, float scaleX, float scaleY, float scaleZ) {
        return new Matrix4f()
                .translate(translateX, translateY, translateZ)
                .rotate(Axis.YN.rotationDegrees(rotation.y()))
                .rotate(Axis.XP.rotationDegrees(rotation.x()))
                .rotate(Axis.ZN.rotationDegrees(rotation.z()))
                .scale(scaleX, scaleY, scaleZ);
    }

    public static Matrix4f rotationMatrix(Vector3f rotations) {
        Matrix4f rot = new Matrix4f();
        rot.rotate(Axis.YN.rotationDegrees(rotations.y()));
        rot.rotate(Axis.XP.rotationDegrees(rotations.x()));
        rot.rotate(Axis.ZN.rotationDegrees(rotations.z()));
        return rot;
    }

//    public static Matrix4f inverseRotationMatrix(Vector3f rotations) {
//        Matrix4f rot = new Matrix4f();
//        rot.rotate(Axis.YN.rotationDegrees(-rotations.y()));
//        rot.rotate(Axis.XP.rotationDegrees(-rotations.x()));
//        rot.rotate(Axis.ZN.rotationDegrees(-rotations.z()));
//        return rot;
//    }

    public static Matrix4f removeCameraTranslation(Matrix4f originalMat, Vector3f camPos) {
        return new Matrix4f(originalMat).translate(camPos);
    }

    public static Matrix4f removeTranslation(Matrix4f originalMat){
        return new Matrix4f(originalMat).setTranslation(0.0F, 0.0F, 0.0F);
    }

//    public static Matrix4f applyOffset(Matrix4f model, Vector3f offset){
//        Matrix4f result =new Matrix4f(model);
//        return result.translate(offset.x(), offset.y(), offset.z());
//    }

    public static Matrix4f applyScale(Matrix4f model, float scale) {
        Matrix4f scaledModel=new Matrix4f(model);
        return scaledModel.scale(scale, scale, scale);
    }
    public static Matrix4f at(Vector3f modelPosition, Vector3f rotation, float scale) {
        return cameraTranslatedModelMatrix(
                modelPosition,
                rotation,
                new Vector3f(scale, scale, scale),
                SoulCameraInfo.getCamPos());
    }
}
