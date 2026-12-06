package net.distant.cosmos.core.client.render.universe.math;

import net.minecraft.client.Minecraft;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Vector3f;

public final class CameraSpace {

    private final Vec3 camera;
    private final Matrix4f view;

    private CameraSpace(Vec3 camera, Matrix4f view){
        this.camera = camera;
        this.view = view;
    }

    public static CameraSpace of(Matrix4f viewMat) {
        Minecraft minecraft = Minecraft.getInstance();
        // no level = title screen panorama, its camera sits at 0 0 0 but the main camera keeps the last spot from the world you quit
        Vec3 camPos = minecraft.level == null ? Vec3.ZERO : minecraft.gameRenderer.getMainCamera().getPosition();

        return new CameraSpace(camPos, ModelMatrices.removeTranslation(viewMat));
    }

    public Matrix4f view() {
        return view;
    }

    public Vec3 position(Vec3 world) {
        return world.subtract(camera);
    }
    // subtracts in double, the world coords are too big for float to hold the small difference
    public Vector3f point(Vector3f world){
        return new Vector3f(
                (float)(world.x - camera.x),
                (float)(world.y - camera.y),
                (float) (world.z - camera.z)
        );
    }
}
