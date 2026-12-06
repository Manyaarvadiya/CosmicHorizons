package net.distant.cosmos.core.client.render.universe.debug;

import net.distant.cosmos.CosmosMod;
import net.distant.cosmos.api.universe.registry.CosmosShape;
import net.distant.cosmos.api.universe.registry.shader.CosmosShader;
import net.distant.cosmos.api.universe.render.RenderData;
import net.distant.cosmos.core.util.CosmosDebug;
import net.minecraft.world.phys.Vec3;
import net.soul.shade.api.render.soul.SoulRenderer;
import net.soul.shade.api.shard.Color;
import net.soul.shade.api.shard.Shard;
import net.soul.shade.api.storage.shader.core.SoulShaderStorage;
import net.soul.shade.api.uniform.SoulUniformMap;
import org.joml.Matrix4f;


public final class BoundRenderer {

    private BoundRenderer() {}

    static final Shard DEBUG_SHARD_BOX = new Shard();
    static final Shard DEBUG_SHARD_SPHERE = new Shard();

    static {
        DEBUG_SHARD_BOX.setName("wire_frame_box")
                .setCull(false)
                .setDepthMask(true)
                .setDepthTest(true)
                .setBlend(true);
        DEBUG_SHARD_SPHERE.setName("wire_frame_sphere")
                .setCull(false)
                .setDepthMask(true)
                .setDepthTest(true)
                .setBlend(true);
    }
    public static final Color RED= new Color(1.0f, 0.0f, 0.0f, 1.0f);
    public static final Color MAGENTA= new Color(0.8f, 0.0f, 1.0f, 1.0f);
    public static final Color YELLOW = new Color(1.0f, 1.0f, 0.0f, 1.0f);
    public static final Color GREEN = new Color(0.0f, 1.0f, 0.0f, 1.0f);

    public static void drawBox(Color color, Matrix4f modelMat, Matrix4f viewMat, Matrix4f projMat){
        CosmosShape.BOUNDING_BOX.bind(DEBUG_SHARD_BOX);
        DEBUG_SHARD_BOX.setShader(SoulShaderStorage.getShader(CosmosMod.MODID, CosmosShader.BOUNDING_WIREFRAME.path()));
        DEBUG_SHARD_BOX.setModel(modelMat);
        DEBUG_SHARD_BOX.setView(viewMat);
        DEBUG_SHARD_BOX.setProjection(projMat);
        DEBUG_SHARD_BOX.setColor(color);
        DEBUG_SHARD_BOX.setUniformMap(new SoulUniformMap().setFloat("LineWidth", 2));
        SoulRenderer.render(DEBUG_SHARD_BOX);
    }

    public static void drawDebugBox(Color color, Matrix4f modelMat, RenderData renderData){
        if (!CosmosDebug.isEnabled()) return;
        drawBox(color != null ? color : RED, modelMat, renderData.viewMat, renderData.projMat);
    }
    public static void drawSphere(Vec3 center, float scale, Color color, Matrix4f viewMat, Matrix4f projMat){
        CosmosShape.BOUNDING_SPHERE.bind(DEBUG_SHARD_SPHERE);
        DEBUG_SHARD_SPHERE.setShader(SoulShaderStorage.getShader(CosmosMod.MODID, CosmosShader.BOUNDING_WIREFRAME.path()));
        DEBUG_SHARD_SPHERE.setModel(center, Vec3.ZERO, new Vec3(scale, scale, scale));
        DEBUG_SHARD_SPHERE.setView(viewMat);
        DEBUG_SHARD_SPHERE.setProjection(projMat);
        DEBUG_SHARD_SPHERE.setColor(color);
        DEBUG_SHARD_SPHERE.setUniformMap(new SoulUniformMap().setFloat("LineWidth", 1));
        SoulRenderer.render(DEBUG_SHARD_SPHERE);
    }
}
