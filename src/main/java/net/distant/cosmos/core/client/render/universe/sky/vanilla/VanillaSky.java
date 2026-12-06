package net.distant.cosmos.core.client.render.universe.sky.vanilla;

import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexBuffer;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.distant.cosmos.core.client.render.universe.sky.SkySettings;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.util.Mth;
import org.joml.Matrix4f;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL32;

public final class VanillaSky {

    private static final float RADIUS = 512.0F;
    private static final float HEIGHT = 16.0F;
    private static final float DEG = (float) (Math.PI / 180.0);
    private static final float NEAR = 0.05F;
    private static final float FAR = 4096.0F;
    private static final int SEGMENT = 45;

    private static final Matrix4f skyProjection = new Matrix4f();

    private static PoseStack poseStack;
    private static Matrix4f projection;
    private static float partialTick;
    private static Camera camera;
    private static boolean foggy;
    private static Runnable fogSetup;
    private static boolean replaying;
    private static VertexBuffer skirt;

    private VanillaSky(){}

    public static void capture(PoseStack ps, Matrix4f proj, float partialTick,
                               Camera camera, boolean foggy, Runnable fogSetup) {
        VanillaSky.poseStack = ps;
        VanillaSky.projection = proj;
        VanillaSky.partialTick = partialTick;
        VanillaSky.camera =camera;
        VanillaSky.foggy = foggy;
        VanillaSky.fogSetup = fogSetup;
    }
    public static boolean isReplaying() {
        return replaying;
    }
    public static void render() {
        if (poseStack == null) return;

        PoseStack stack = poseStack;
        poseStack = null;
        if(!SkySettings.skybox() || SkySettings.atmosphere()) {
            release();
            return;
        }

        RenderSystem.setShader(GameRenderer::getPositionShader);
        RenderSystem.disableDepthTest();
        RenderSystem.depthMask(false);
        RenderSystem.enableCull();
        RenderSystem.enableBlend();
        RenderSystem.blendFunc(GlStateManager.SourceFactor.ONE, GlStateManager.DestFactor.ONE);
        GL11.glEnable(GL32.GL_DEPTH_CLAMP);

        replaying = true;
        try {
            Minecraft.getInstance().levelRenderer.renderSky(stack, projection(), partialTick, camera, foggy, fogSetup);
        }finally {
            replaying = false;
            GL11.glDisable(GL32.GL_DEPTH_CLAMP);
            RenderSystem.enableDepthTest();
            RenderSystem.depthMask(true);
            RenderSystem.disableBlend();
            RenderSystem.defaultBlendFunc();
            release();
        }
    }


    public static VertexBuffer skirt() {
        if (skirt == null) skirt =buildSkirt();
        return skirt;
    }

    private static void release() {
        projection = null;
        camera = null;
        fogSetup = null;
    }

    private static Matrix4f projection(){
        skyProjection.set(projection);
        // only perspective matrices (m33 0, m23 -1) get the near / far swap, the rest go through untouched
        if (projection.m33() != 0.0F || projection.m23() != -1.0F) return skyProjection;

        skyProjection.m22(-(FAR + NEAR) / (FAR-NEAR));
        skyProjection.m32(-2.0F * FAR*NEAR / (FAR - NEAR));
        return skyProjection;
    }

    private static VertexBuffer buildSkirt(){
        BufferBuilder builder= Tesselator.getInstance().getBuilder();
        builder.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION);

        for(int startDeg=-180; startDeg < 180; startDeg += SEGMENT){
            int endDeg = startDeg+SEGMENT;
            vertex(builder, startDeg, HEIGHT);
            vertex(builder, endDeg, HEIGHT);
            vertex(builder, endDeg, -HEIGHT);
            vertex(builder, startDeg, -HEIGHT);
        }

        VertexBuffer buf = new VertexBuffer(VertexBuffer.Usage.STATIC);
        buf.bind();
        buf.upload(builder.end());
        VertexBuffer.unbind();
        return buf;
    }

    private static void vertex(BufferBuilder builder, int degrees, float height) {
        builder.vertex(RADIUS * Mth.cos(degrees * DEG), height, RADIUS * Mth.sin(degrees*DEG)).endVertex();
    }
}