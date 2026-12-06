package net.distant.cosmos.api.universe.render;

import net.distant.cosmos.api.universe.Cosmos;
import net.distant.cosmos.api.universe.render.cull.FrustumCuller;
import net.distant.cosmos.api.universe.render.lod.DetailTier;
import net.soul.shade.api.shard.Shard;
import org.joml.Matrix4f;
import org.joml.Vector2f;
import org.joml.Vector3d;
import org.joml.Vector3f;

public class RenderData {

    public float partialTick;
    public float fov;
    public float aspectRatio;
    public float renderDistance;
    public int lod=1; // 1 is the most detailed and 5 is the lowest detial

    public FrustumCuller frustum;
    public Vector2f screenDimensions = new Vector2f();
    public Vector3f playerPosition=new Vector3f();
    public Vector3f cameraPosition = new Vector3f();

    public Vector3d cameraPositionD = new Vector3d(); // double version for the far away math

    public Matrix4f projMat = new Matrix4f();
    public Matrix4f projMatNormal = new Matrix4f();
    public Matrix4f viewMat = new Matrix4f();
    public Matrix4f viewMatNoTranslation = new Matrix4f();

    public String dimensionId;

    public String namespace = Cosmos.MODID; // decides which shader variant namespace gets used

    public DetailTier tier() {
        return DetailTier.of(lod);
    }

    // the model matrix is the caller's, view and projection are this frame's
    public void pose(Shard shard, Matrix4f model) {
        shard.setModel(model);
        shard.setView(viewMat);
        shard.setProjection(projMat);
    }

    // the frustum is shared, not cloned
    public RenderData copy(){
        RenderData data = new RenderData();
        data.partialTick = partialTick;
        data.fov = fov;
        data.aspectRatio = aspectRatio;
        data.renderDistance = renderDistance;
        data.lod = lod;
        data.frustum = frustum;

        data.screenDimensions = new Vector2f(screenDimensions);
        data.playerPosition = new Vector3f(playerPosition);
        data.cameraPosition = new Vector3f(cameraPosition);
        data.cameraPositionD = new Vector3d(cameraPositionD);
        data.projMat = new Matrix4f(projMat);
        data.projMatNormal = new Matrix4f(projMatNormal);
        data.viewMat = new Matrix4f(viewMat);
        data.viewMatNoTranslation = new Matrix4f(viewMatNoTranslation);
        data.dimensionId = dimensionId;
        data.namespace = namespace;
        return data;
    }
}