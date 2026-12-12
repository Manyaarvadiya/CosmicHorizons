package net.distant.cosmos.core.client.render.universe.shadow;

import net.distant.cosmos.api.universe.Cosmos;
import net.distant.cosmos.api.universe.data.StarScape;
import net.distant.cosmos.api.universe.registry.post.CosmosPostShader;
import net.distant.cosmos.api.universe.render.CosmosRenderer;
import net.distant.cosmos.api.universe.render.RenderData;
import net.distant.cosmos.core.client.render.universe.compat.ShaderCompat;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.player.Player;
import net.soul.shade.api.attachment.AttachmentProvider;
import net.soul.shade.api.frame.buffer.SoulFBO;
import net.soul.shade.api.render.minecraft.SoulLevelRenderer;
import net.soul.shade.api.sampler.SoulSampler;
import net.soul.shade.api.sampler.SoulSamplerMap;
import net.soul.shade.api.shader.post.Fragment;
import net.soul.shade.api.state.SoulBlendMode;
import net.soul.shade.api.storage.shader.post.SoulPostShaderStorage;
import net.soul.shade.impl.client.setting.ShadeGraphicsStorage;
import org.joml.Matrix4f;
import org.joml.Vector3f;

public class ShadowRenderer implements CosmosRenderer {

    private static boolean renderingShadowMap;

    private SoulFBO shadowMap;
    private Fragment lighting;
    private Vector3f lastLightDir= null;
    private static final float LIGHT_DIR_THRESHOLD_SQ = 0.035f;
    private int lastShadowQuality = -1;

    public static boolean isRenderingShadowMap() {
        return renderingShadowMap;
    }

    @Override
    public void onInit(RenderData renderData) {
        lighting = new Fragment();
        lighting.setBlend(true).setBlendMode(SoulBlendMode.DEFAULT);
        shadowMap = ShadowMaps.buildFBO(2048);

        shadowMap.registerToStorage(Cosmos.MODID, "shadow_map");
        lastShadowQuality = 2048;
    }
    @Override
    public void afterParticles(RenderData renderData) {
        if (ShaderCompat.isShaderPackInUse()) return;
        if (!isInSystemDimension(renderData)) return;

        ShadeGraphicsStorage.TabWrapper spaceLight = ShadeGraphicsStorage.tab("Cosmic Horizons").tab("Space Light");
        if (!(Boolean) spaceLight.get("Space Light")) return;

        StarScape starScape = Cosmos.getCurrent();
        if (starScape == null) return;
        int quality = resolveQuality(spaceLight);
        if (quality != lastShadowQuality) {
            if (shadowMap != null) shadowMap.cleanup();

            shadowMap = ShadowMaps.buildFBO(quality);
            shadowMap.registerToStorage(Cosmos.MODID, "shadow_map");
            lastShadowQuality = quality;
        }
        Vector3f camPos = renderData.cameraPosition;
        Vector3f starPos = getLightPosition(starScape);
        Vector3f lightDir = new Vector3f(camPos).sub(starPos).normalize();

        // light only moves once it drifts past the threshold
        if (lastLightDir == null || lastLightDir.distanceSquared(lightDir) > LIGHT_DIR_THRESHOLD_SQ)
            lastLightDir=new Vector3f(lightDir);

        // fractional cam pos for the composite shader
        Vector3f fract = new Vector3f(
                (float)(renderData.cameraPositionD.x - Math.floor(renderData.cameraPositionD.x)),
                (float) (renderData.cameraPositionD.y - Math.floor(renderData.cameraPositionD.y)),
                (float) (renderData.cameraPositionD.z - Math.floor(renderData.cameraPositionD.z)));

        float shadowRange = ((Number) spaceLight.get("Shadow Range")).floatValue();
        ShadowMaps.LightMatrices lightMats= ShadowMaps.builder()
                .shadowMapSize(lastShadowQuality)
                .cameraPos(camPos)
                .lightDir(lastLightDir)
                .lightDistance(100 + shadowRange - 40)
                .frustumExtent(shadowRange)
                .nearPlane(0.05f)
                .farPlane(1024)
                .texelSnap(true)
                .build();

        Vector3f lpos = new Vector3f(lightMats.lightPos()).sub(camPos);
        Matrix4f lview = ShadowMaps.buildViewMatrix(lpos, new Vector3f());
        Matrix4f lpv = ShadowMaps.combinedMatrix(lightMats.projection(), lview);

        // falls back to 2048 if the bind fails
        try {
            shadowMap.bind();
        } catch (Exception shadowMapFailure) {
            shadowMap = ShadowMaps.buildFBO(2048);
            lastShadowQuality = 2048;
        }

        renderingShadowMap = true;
        try {
            SoulLevelRenderer.render(
                    Minecraft.getInstance().cameraEntity,
                    lightMats.view(), lightMats.projection(),
                    lightMats.lightPos(),
                    4f, renderData.partialTick,
                    67, false,true, (Boolean) spaceLight.get("Entity Shadows"), false, true, false);
        } finally {
            renderingShadowMap = false;
            shadowMap.unbind();
        }

        float pixelation = switch ((String) spaceLight.get("Pixelation")){
            case "16X" -> 16f;
            case "32X" -> 32f;
            case "64X" -> 64f;
            default -> 0f;
        };

        Vector3f lcol = (Boolean) spaceLight.get("Colored Lighting") ? starScape.lightColor : new Vector3f(1f);

        lighting.setShader(SoulPostShaderStorage.get(Cosmos.MODID,CosmosPostShader.SHADOW_COMPOSITE.path()));
        lighting.setFBOMode(false);
        lighting.setUniform("LightDir", lastLightDir);
        lighting.setUniform("LightColor", lcol);
        lighting.setUniform("LightProjectionViewMat", lpv);
        lighting.setUniform("CameraPositionFract", fract);

        lighting.setUniform("Pixelation",pixelation);
        lighting.setUniform("Blur", (Boolean) spaceLight.get("Blur"));
        lighting.setSamplerMap(new SoulSamplerMap()
                .set("AlbedoSampler",  new SoulSampler(AttachmentProvider.getTextureId("shade", "albedo")))
                .set("NormalSampler",  new SoulSampler(AttachmentProvider.getTextureId("shade", "normal")))
                .set("ShadowSampler",  new SoulSampler(shadowMap.getDepthTexture())));
        lighting.passMcDepthSampler("DepthSampler");

        lighting.shade();
    }

    public static Vector3f getLightPosition(StarScape starScape) {
        if (starScape != null && !starScape.stars().isEmpty()) {
            return new Vector3f(starScape.stars().get(0).model.position);
        }
        return new Vector3f(0f, 100f, 0f);
    }

    private static int resolveQuality(ShadeGraphicsStorage.TabWrapper spaceLight) {
        return switch ((String) spaceLight.get("Shadow Quality")) {
            case "Medium" -> 2048;
            case "High" -> 4096;
            case "Ultra" -> 8192;
            default -> 1024;
        };
    }

    private static boolean isInSystemDimension(RenderData renderData){
        Player player = Minecraft.getInstance().player;
        if(player == null) return false;
        StarScape starScape = Cosmos.getCurrent();

        if(starScape == null || starScape.dimensionId == null) return false;
        return renderData.dimensionId != null && renderData.dimensionId.equals(starScape.dimensionId);
    }
}