package net.distant.cosmos.core.client.render.universe.compat;

import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import net.distant.cosmos.CosmosCompat;
import net.distant.cosmos.CosmosMod;
import net.distant.cosmos.core.client.render.universe.shadow.ShadowRenderer;
import net.distant.cosmos.core.client.render.universe.sky.SkySettings;
import net.distant.cosmos.core.client.render.universe.sky.atmosphere.SkyAtmosphereRenderer;
import net.distant.cosmos.core.suit.SpaceSuitMovement;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.level.material.FogType;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.soul.shade.api.attachment.AttachmentProvider;
import net.soul.shade.api.render.minecraft.SoulLevelRenderer;
import net.soul.shade.api.sampler.SoulSampler;
import net.soul.shade.api.sampler.SoulSamplerMap;
import net.soul.shade.api.shader.post.Fragment;
import net.soul.shade.api.shader.post.SoulPostShader;
import net.soul.shade.api.state.SoulBlendMode;
import net.soul.shade.api.storage.shader.post.SoulPostShaderStorage;
import net.soul.shade.api.uniform.SoulUniformMap;
import net.soul.shade.impl.client.extension.maintarget.MainTargetAccessor;
import net.soul.shade.impl.client.extension.maintarget.MainTargetExtension;
import org.joml.Matrix4f;
import org.lwjgl.opengl.GL32C;

import java.nio.ByteBuffer;

@OnlyIn(Dist.CLIENT)
@Mod.EventBusSubscriber(modid = CosmosMod.MODID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
public final class DistantHorizonsCompat {

    private static final String BLOOM_MASK_SHADER = "sky/compat/dh_bloom_mask";
    private static final String ALTITUDE_BLEND_SHADER = "sky/compat/dh_altitude_blend";
    private static final long CONFIG_REFRESH_NANOS = 500_000_000L;

    // camera height as a share of the escape radius. the horizon cut starts first, then the lods fade out
    private static final float HORIZON_HIDE_START = 0.20f;
    private static final float HORIZON_HIDE_END = 0.34f;
    private static final float ALTITUDE_FADE_START = 0.24f;
    private static final float ALTITUDE_FADE_END = 0.42f;
    // under OFF the lods dont render at all, over FULL the blend pass has nothing to do
    private static final float LOD_VISIBILITY_OFF = 0.002f;
    private static final float LOD_VISIBILITY_FULL = 0.998f;
    private static final float HORIZON_HIDE_ON = 0.002f;
    // dh's own far fade only runs while the lods are about fully shown
    private static final float DH_FADE_MIN_VISIBILITY = 0.95f;

    private static int farFadeProgramId = -1;
    private static int farFadeStartUniform = -1;
    private static int farFadeEndUniform = -1;

    private static long lastConfigReadNanos;
    private static float cachedLodDistanceBlocks;
    // what we last told dh, null = nothing set so dh keeps the users setting
    private static Boolean appliedDhFogSuppress;
    private static Boolean appliedDhCloudSuppress;

    private static boolean dhRenderedThisFrame;
    private static boolean dhRenderedLastFrame;
    private static boolean atmosphereRenderedThisFrame;
    private static float atmosphereFade = 1f;
    private static float atmosphereRenderDistanceBlocks;
    private static boolean dhFarFadeHandledFogThisFrame;
    // 1 = lods fully drawn, goes down to 0 while climbing out of the atmosphere
    private static float dhLodVisibility = 1f;
    // 0 on the ground, 1 high up. how much of the lods past the planet horizon get cut
    private static float dhHorizonHideAmount = 0f;
    // y of the horizon direction seen from the camera, the shaders hide lod pixels that look higher than this
    private static float dhHorizonDirectionY = 1f;
    private static int dhDepthTexId = -1;
    // how dh wrote its depth. reverse z = near is 1 and far is 0, zero to one = ndc z range instead of -1..1
    private static boolean dhReverseZ;
    private static boolean dhZeroToOne;
    private static final Matrix4f projTmp = new Matrix4f();
    private static final Matrix4f viewTmp = new Matrix4f();
    private static final float[] clipPlanes = new float[2];
    // inverse of dh's projection * view, the shaders unproject a depth pixel with it
    private static final Matrix4f dhScreenToEyeMatrix = new Matrix4f();
    private static boolean dhScreenToEyeMatrixValid;

    // only the outermost dh pass touches the draw buffers, a nested one just counts
    private static int dhPassNesting;
    private static boolean mainTargetLimitedToOneBuffer;
    private static boolean skySnapshotCapturedThisPass;
    private static boolean loggedFirstFarFadeSync;
    private static boolean loggedFirstMainTargetLimit;
    private static boolean loggedFirstBloomOcclusion;
    private static boolean loggedFirstLodCapture;

    private static Fragment bloomMaskFragment;
    private static final SoulUniformMap bloomMaskUniforms = new SoulUniformMap();
    private static SoulSamplerMap bloomMaskSamplers;
    private static int lastBloomMaskMcDepthTex = -1;
    private static int lastBloomMaskDepthTex = -1;

    // copy of the frame taken right before dh draws, blended back over the lods while climbing
    private static int skySnapshotFbo = -1;
    private static int skySnapshotTex = -1;
    private static int skySnapshotWidth = -1;
    private static int skySnapshotHeight = -1;
    private static Fragment altitudeBlendFragment;
    private static final SoulUniformMap altitudeBlendUniforms = new SoulUniformMap();
    private static SoulSamplerMap altitudeBlendSamplers;
    private static int lastAltitudeBlendSkyTex = -1;
    private static int lastAltitudeBlendMcDepthTex = -1;
    private static int lastAltitudeBlendDepthTex = -1;
    private static final ShaderCompat.GlStateSnapshot dhPassGlState = new ShaderCompat.GlStateSnapshot();

    private DistantHorizonsCompat() {
    }

    public static boolean isLoaded() {
        return CosmosCompat.DistantHorizons;
    }

    public static void beginFrame(){
        if (!CosmosCompat.DistantHorizons) return;

        // dh threw in the middle of a pass, give the main target its buffers back
        if (dhPassNesting > 0) {
            dhPassNesting = 0;
            skySnapshotCapturedThisPass = false;
            if (mainTargetLimitedToOneBuffer) {
                mainTargetLimitedToOneBuffer = false;
                restoreMainTargetDrawBuffers();
            }
        }

        dhRenderedLastFrame = dhRenderedThisFrame;
        dhRenderedThisFrame = false;
        resetFrameState();
    }

    private static void resetFrameState() {
        atmosphereRenderedThisFrame = false;
        atmosphereFade = 1f;
        atmosphereRenderDistanceBlocks = 0f;
        dhFarFadeHandledFogThisFrame = false;
        dhLodVisibility = 1f;
        dhHorizonHideAmount = 0f;
        dhHorizonDirectionY = 1f;
        dhDepthTexId = -1;
        dhReverseZ = false;
        dhZeroToOne = false;
        dhScreenToEyeMatrixValid = false;
    }

    public static void setAtmosphereFrameState(float atmosphereVisibility, float vanillaRenderDistanceBlocks) {
        if(!CosmosCompat.DistantHorizons) return;
        atmosphereRenderedThisFrame = true;
        atmosphereFade = Mth.clamp(atmosphereVisibility, 0f, 1f);
        atmosphereRenderDistanceBlocks = Math.max(vanillaRenderDistanceBlocks, 0f);
    }


    public static boolean didFarFadeHandleFogThisFrame() {
        return dhFarFadeHandledFogThisFrame;
    }

    // runs at the tail of onApplyUniforms so dh's fade program is still bound, no need to get at its uniform fields
    public static void applyFarFadeUniformOverride() {
        if (!CosmosCompat.DistantHorizons || ShaderCompat.isShaderPackInUse()) return;
        // only where our atmosphere fog is drawn, so not in space and not under water or lava
        if (!atmosphereRenderedThisFrame || !SkySettings.skybox() || !SkySettings.atmosphere() || isInSpaceDimension()) return;

        Minecraft mc = Minecraft.getInstance();
        if (mc.gameRenderer == null
                || mc.gameRenderer.getMainCamera().getFluidInCamera() != FogType.NONE){
            return;
        }

        float lodDistanceBlocks = readConfiguredLodDistanceBlocks();
        if (lodDistanceBlocks <= 0f) return;

        int program = GL32C.glGetInteger(GL32C.GL_CURRENT_PROGRAM);
        if (program <= 0) return;
        if (program != farFadeProgramId) {
            farFadeProgramId = program;
            // int startLoc = farFadeStartLocField.getInt(farFadeShader);  // used to read the location field of the shader
            farFadeStartUniform = GL32C.glGetUniformLocation(program, "uStartFadeBlockDistance");
            farFadeEndUniform = GL32C.glGetUniformLocation(program, "uEndFadeBlockDistance");
            if (farFadeStartUniform < 0 || farFadeEndUniform < 0) {
                CosmosMod.LOGGER.warn("[DistantHorizonsCompat] DH far fade program has no fade distance uniforms (start={}, end={}), leaving its fade alone", farFadeStartUniform, farFadeEndUniform);
            }
        }
        if (farFadeStartUniform < 0 || farFadeEndUniform < 0) return;

        // feed dh's far fade our fog range so the lods fade out in the same haze as the terrain
        float terrainFogDistance = Math.max(atmosphereRenderDistanceBlocks, lodDistanceBlocks);
        float fogEnd = terrainFogDistance * SkyAtmosphereRenderer.DH_FOG_END;
        float fogStart = fogEnd * Mth.lerp(1f - atmosphereFade, SkyAtmosphereRenderer.DH_FOG_START, SkyAtmosphereRenderer.FOG_END);
        // start has to stay under end or the fade runs backwards
        fogStart = Math.min(fogStart, Math.max(fogEnd - 4f, 0f));

        GL32C.glUniform1f(farFadeStartUniform, fogStart);
        GL32C.glUniform1f(farFadeEndUniform, fogEnd);
        dhFarFadeHandledFogThisFrame = true;
        if (!loggedFirstFarFadeSync) {
            loggedFirstFarFadeSync = true;
            CosmosMod.LOGGER.info("[DistantHorizonsCompat] Synced DH far fade uniforms (program={}, start={}, end={})", program, fogStart, fogEnd);
        }
    }

    // lod tiles are flat so from orbit they stick out past the curve of the planet. fade them out by height and hide whatever is past the horizon
    public static void updatePlanetTransition(double cameraHeight, float dimensionEscapeRadius,
                                              float hostSurfaceRadius, float hostEscapeRadius) {
        if (!CosmosCompat.DistantHorizons || dimensionEscapeRadius <= 0f) {
            dhLodVisibility = 1f;
            dhHorizonHideAmount = 0f;
            dhHorizonDirectionY = 1f;
            return;
        }
        float heightFrac = Mth.clamp((float) (cameraHeight / dimensionEscapeRadius), 0f, 1f);
        float fadeT = Mth.clamp((heightFrac - ALTITUDE_FADE_START) / (ALTITUDE_FADE_END - ALTITUDE_FADE_START), 0f, 1f);
        // smoothstep written out
        float fadeSmooth = fadeT * fadeT * (3f - 2f * fadeT);
        dhLodVisibility = 1f - fadeSmooth;


        if (hostSurfaceRadius > 0f && hostEscapeRadius > hostSurfaceRadius) {
            float horizonT = Mth.clamp((heightFrac - HORIZON_HIDE_START) / (HORIZON_HIDE_END - HORIZON_HIDE_START), 0f, 1f);
            // smoothstep again, the horizon cut ramps in a bit before the lods start fading
            dhHorizonHideAmount = horizonT * horizonT * (3f - 2f * horizonT);
            // distance from the planet center, taken from the height share between surface and escape radius. max keeps it just off the surface
            float distanceToPlanetCenter = Math.max(hostSurfaceRadius + (hostEscapeRadius - hostSurfaceRadius) * heightFrac, hostSurfaceRadius * 1.0001f);
            // sin of the angle the planet covers as seen from up here
            float planetAngleSin = Mth.clamp(hostSurfaceRadius / distanceToPlanetCenter, 0f, 1f);
            // the horizon points that far off straight down, so its y is minus the cos
            float horizonY = (float) -Math.sqrt(Math.max(0.0, 1.0 - (double) planetAngleSin * planetAngleSin));
            // eases from a bit above flat to the real horizon while the effect ramps in
            dhHorizonDirectionY = Mth.lerp(dhHorizonHideAmount, 0.05f, horizonY);
        } else {
            dhHorizonHideAmount = 0f;
            dhHorizonDirectionY = 1f;
        }
    }

    public static float dhLodVisibility() {
        return dhLodVisibility;
    }

    public static float dhHorizonHideAmount() {
        return dhHorizonHideAmount;
    }

    public static float dhHorizonDirectionY() {
        return dhHorizonDirectionY;
    }

    private static boolean needsAltitudeBlendPass() {
        return !shouldSkipLodRendering() && (dhLodVisibility < LOD_VISIBILITY_FULL || dhHorizonHideAmount > HORIZON_HIDE_ON);
    }

    public static boolean isShadowOrSoulShadePass(){
        return ShadowRenderer.isRenderingShadowMap() || SoulLevelRenderer.inProcess();
    }

    public static boolean isInSpaceDimension() {
        ClientLevel level = Minecraft.getInstance().level;
        if (level == null) return false;
        return SpaceSuitMovement.isInSpace(level);
    }

    public static boolean shouldSkipLodRendering() {
        return isShadowOrSoulShadePass() || isInSpaceDimension() || dhLodVisibility <= LOD_VISIBILITY_OFF;
    }

    public static boolean shouldSkipFadePass() {
        return isShadowOrSoulShadePass() || isInSpaceDimension()
                || dhLodVisibility < DH_FADE_MIN_VISIBILITY || dhHorizonHideAmount > 0.05f;
    }

    // soulshade puts a bloom attachment on the main target and dh only writes one output, with both bound dh bleeds into the bloom.
    // so one draw buffer while dh draws
    public static void beginDhMainTargetPass() {
        beginDhMainTargetPass(false);
    }

    public static void beginDhMainTargetPass(boolean captureSkyForAltitudeFade){
        if(!CosmosCompat.DistantHorizons || ShaderCompat.isShaderPackInUse()) return;
        dhPassNesting++;
        if(dhPassNesting > 1) return;

        skySnapshotCapturedThisPass = false;
        // copy of the frame before dh draws into it, the altitude blend puts the sky back over the lods from it. only the main lod pass asks for this
        if(captureSkyForAltitudeFade && needsAltitudeBlendPass()) {
            skySnapshotCapturedThisPass = captureSkySnapshot();
        }


        RenderTarget mainTarget = Minecraft.getInstance().getMainRenderTarget();
        // no soulshade attachments on the main target = nothing for dh to bleed into
        if (!(mainTarget instanceof MainTargetAccessor soulShadeTarget) || soulShadeTarget.shade$getMaxAttachmentLocation() <= 0) {
            mainTargetLimitedToOneBuffer = false;
            return;
        }
        if (mainTarget.frameBufferId <= 0) {
            mainTargetLimitedToOneBuffer = false;
            return;
        }

        // glDrawBuffers goes to the bound fbo, so the main target is only bound arround this one call
        int prevDrawFbo = GL32C.glGetInteger(GL32C.GL_DRAW_FRAMEBUFFER_BINDING);
        if (prevDrawFbo != mainTarget.frameBufferId) {
            GlStateManager._glBindFramebuffer(GL32C.GL_DRAW_FRAMEBUFFER, mainTarget.frameBufferId);
        }
        GL32C.glDrawBuffers(GL32C.GL_COLOR_ATTACHMENT0);
        if (prevDrawFbo != mainTarget.frameBufferId) {
            GlStateManager._glBindFramebuffer(GL32C.GL_DRAW_FRAMEBUFFER, prevDrawFbo);
        }
        mainTargetLimitedToOneBuffer = true;
        if (!loggedFirstMainTargetLimit) {
            loggedFirstMainTargetLimit = true;
            CosmosMod.LOGGER.info("[DistantHorizonsCompat] Active SoulShade MRT guard on MainTarget (maxAttachmentLocation={})",
                    soulShadeTarget.shade$getMaxAttachmentLocation());
        }
    }

    public static void endDhMainTargetPass(boolean isLodPass){
        if(!CosmosCompat.DistantHorizons || ShaderCompat.isShaderPackInUse()) return;
        if(dhPassNesting <= 0) return;
        dhPassNesting--;
        if (dhPassNesting > 0) return;

        boolean hadSkySnapshot = skySnapshotCapturedThisPass;
        skySnapshotCapturedThisPass = false;

        if(isLodPass && hasActiveDepthThisFrame()) {
            // sky back over the lods first (while climbing), then the glow behind them goes
            if (hadSkySnapshot && needsAltitudeBlendPass()) {
                blendSkySnapshotOverDh();
            }
            occludeSkyBloomWithDh();
        }

        if (mainTargetLimitedToOneBuffer) {
            mainTargetLimitedToOneBuffer = false;
            restoreMainTargetDrawBuffers();
        }
    }

    private static void restoreMainTargetDrawBuffers() {
        RenderTarget mainTarget = Minecraft.getInstance().getMainRenderTarget();
        if(!(mainTarget instanceof MainTargetExtension soulShadeMainTarget) || mainTarget.frameBufferId <= 0) return;

        int prevDrawFbo = GL32C.glGetInteger(GL32C.GL_DRAW_FRAMEBUFFER_BINDING);
        int prevReadFbo=GL32C.glGetInteger(GL32C.GL_READ_FRAMEBUFFER_BINDING);
        // soulshade puts its attachments and draw buffers back on the main target
        soulShadeMainTarget.shade$bindWriteWithMRT(false);
        if (prevDrawFbo != mainTarget.frameBufferId){
            GlStateManager._glBindFramebuffer(GL32C.GL_DRAW_FRAMEBUFFER, prevDrawFbo);
        }
        if(prevReadFbo != mainTarget.frameBufferId){
            GlStateManager._glBindFramebuffer(GL32C.GL_READ_FRAMEBUFFER, prevReadFbo);
        }
    }

    private static boolean captureSkySnapshot() {
        RenderTarget mainTarget = Minecraft.getInstance().getMainRenderTarget();
        if (mainTarget.frameBufferId <= 0 || mainTarget.width <= 0 || mainTarget.height <= 0) return false;
        if(!ensureSkySnapshotBuffer(mainTarget.width, mainTarget.height)) return false;

        int prevReadFbo = GL32C.glGetInteger(GL32C.GL_READ_FRAMEBUFFER_BINDING);
        int prevDrawFbo = GL32C.glGetInteger(GL32C.GL_DRAW_FRAMEBUFFER_BINDING);
        boolean wasScissor = GL32C.glIsEnabled(GL32C.GL_SCISSOR_TEST);
        int prevReadBuffer = -1;
        try {
            if (wasScissor) GL32C.glDisable(GL32C.GL_SCISSOR_TEST);
            GlStateManager._glBindFramebuffer(GL32C.GL_READ_FRAMEBUFFER, mainTarget.frameBufferId);
            // the blit reads from the read buffer, it has to be attachment 0 for the copy (put back in finally)
            prevReadBuffer = GL32C.glGetInteger(GL32C.GL_READ_BUFFER);
            if (prevReadBuffer != GL32C.GL_COLOR_ATTACHMENT0) {
                GL32C.glReadBuffer(GL32C.GL_COLOR_ATTACHMENT0);
            }
            GlStateManager._glBindFramebuffer(GL32C.GL_DRAW_FRAMEBUFFER, skySnapshotFbo);
            GL32C.glBlitFramebuffer(
                    0, 0, mainTarget.width, mainTarget.height,
                    0, 0, skySnapshotWidth, skySnapshotHeight,
                    GL32C.GL_COLOR_BUFFER_BIT, GL32C.GL_NEAREST);
            return true;
        } catch(Throwable ignored) {
            // no snapshot just means no sky blend this frame
            return false;
        } finally {
            if(prevReadBuffer > 0 && prevReadBuffer != GL32C.GL_COLOR_ATTACHMENT0) {
                GlStateManager._glBindFramebuffer(GL32C.GL_READ_FRAMEBUFFER, mainTarget.frameBufferId);
                GL32C.glReadBuffer(prevReadBuffer);
            }
            if (wasScissor) GL32C.glEnable(GL32C.GL_SCISSOR_TEST);
            GlStateManager._glBindFramebuffer(GL32C.GL_READ_FRAMEBUFFER, prevReadFbo);
            GlStateManager._glBindFramebuffer(GL32C.GL_DRAW_FRAMEBUFFER, prevDrawFbo);
        }
    }

    private static boolean ensureSkySnapshotBuffer(int width, int height) {
        if(skySnapshotFbo > 0 && skySnapshotTex > 0 && skySnapshotWidth == width && skySnapshotHeight == height) {
            return true;
        }
        destroySkySnapshotBuffer();

        int prevDrawFbo = GL32C.glGetInteger(GL32C.GL_DRAW_FRAMEBUFFER_BINDING);
        int prevActiveUnit = GL32C.glGetInteger(GL32C.GL_ACTIVE_TEXTURE);
        int prevTex = GL32C.glGetInteger(GL32C.GL_TEXTURE_BINDING_2D);
        try {
            skySnapshotTex = GL32C.glGenTextures();
            GL32C.glBindTexture(GL32C.GL_TEXTURE_2D, skySnapshotTex);
            // 16f so a hdr sky doesnt clip in the copy
            GL32C.glTexImage2D(GL32C.GL_TEXTURE_2D, 0, GL32C.GL_RGBA16F, width, height, 0, GL32C.GL_RGBA, GL32C.GL_FLOAT, (ByteBuffer) null);
            GL32C.glTexParameteri(GL32C.GL_TEXTURE_2D, GL32C.GL_TEXTURE_MIN_FILTER, GL32C.GL_NEAREST);
            GL32C.glTexParameteri(GL32C.GL_TEXTURE_2D, GL32C.GL_TEXTURE_MAG_FILTER, GL32C.GL_NEAREST);
            GL32C.glTexParameteri(GL32C.GL_TEXTURE_2D, GL32C.GL_TEXTURE_WRAP_S, GL32C.GL_CLAMP_TO_EDGE);
            GL32C.glTexParameteri(GL32C.GL_TEXTURE_2D, GL32C.GL_TEXTURE_WRAP_T, GL32C.GL_CLAMP_TO_EDGE);

            skySnapshotFbo = GL32C.glGenFramebuffers();
            GlStateManager._glBindFramebuffer(GL32C.GL_DRAW_FRAMEBUFFER, skySnapshotFbo);
            GL32C.glFramebufferTexture2D(GL32C.GL_DRAW_FRAMEBUFFER, GL32C.GL_COLOR_ATTACHMENT0, GL32C.GL_TEXTURE_2D, skySnapshotTex, 0);
            GL32C.glDrawBuffers(GL32C.GL_COLOR_ATTACHMENT0);
            if(GL32C.glCheckFramebufferStatus(GL32C.GL_DRAW_FRAMEBUFFER) != GL32C.GL_FRAMEBUFFER_COMPLETE) {
                destroySkySnapshotBuffer();
                return false;
            }
            skySnapshotWidth = width;
            skySnapshotHeight = height;
            return true;
        } finally {
            GL32C.glActiveTexture(prevActiveUnit);
            GL32C.glBindTexture(GL32C.GL_TEXTURE_2D, prevTex);
            GlStateManager._glBindFramebuffer(GL32C.GL_DRAW_FRAMEBUFFER, prevDrawFbo);
        }
    }

    private static void destroySkySnapshotBuffer() {
        int staleFbo = skySnapshotFbo;
        int staleTex = skySnapshotTex;
        skySnapshotFbo = -1;
        skySnapshotTex = -1;
        skySnapshotWidth = -1;
        skySnapshotHeight = -1;
        lastAltitudeBlendSkyTex = -1;
        altitudeBlendSamplers = null;

        if (staleFbo <= 0 && staleTex <= 0) return;
        // reload / logout can run on another thread, gl deletes have to happen on the render thread
        Runnable freeSnapshot = () -> {
            if (staleFbo > 0) GL32C.glDeleteFramebuffers(staleFbo);
            if (staleTex > 0) GL32C.glDeleteTextures(staleTex);
        };
        if(RenderSystem.isOnRenderThread()){
            freeSnapshot.run();
        } else {
            RenderSystem.recordRenderCall(freeSnapshot::run);
        }
    }

    private static void closeFragmentSafely(Fragment fragment) {
        if(fragment == null) return;
        if(RenderSystem.isOnRenderThread()) {
            fragment.close();
        } else {
            RenderSystem.recordRenderCall(fragment::close);
        }
    }

    private static void uploadDhUniforms(SoulUniformMap uniforms) {
        uniforms.setInt("DhReverseZ", dhReverseZ ? 1 : 0);
        uniforms.setInt("DhZeroToOne", dhZeroToOne ? 1 : 0);
        uniforms.setFloat("DhLodVisibility", Mth.clamp(dhLodVisibility, 0f, 1f));
        uniforms.setFloat("DhHorizonDirectionY", dhHorizonDirectionY);
        uniforms.setFloat("DhHorizonHideAmount", dhHorizonHideAmount);
        uniforms.setMat4("DhScreenToEyeMatrix", dhScreenToEyeMatrix);
    }

    private static void blendSkySnapshotOverDh(){
        if (skySnapshotTex <= 0) return;
        RenderTarget mainTarget = Minecraft.getInstance().getMainRenderTarget();
        int mcDepthTexId = mainTarget.getDepthTextureId();
        if (mainTarget.frameBufferId <= 0 || mcDepthTexId <= 0) return;

        SoulPostShader shader = SoulPostShaderStorage.get(CosmosMod.MODID, ALTITUDE_BLEND_SHADER);
        if (shader == null || !shader.isValid()) return;
        if(altitudeBlendFragment == null) {
            altitudeBlendFragment = new Fragment();
            altitudeBlendFragment.setFBOMode(false);
            altitudeBlendFragment.setBlend(true).setBlendMode(SoulBlendMode.DEFAULT);
        }
        altitudeBlendFragment.setShader(shader);
        uploadDhUniforms(altitudeBlendUniforms);
        altitudeBlendFragment.setUniformMap(altitudeBlendUniforms);

        // sampler map is only rebuilt when one of the textures changed
        if (altitudeBlendSamplers == null
                || lastAltitudeBlendSkyTex != skySnapshotTex
                || lastAltitudeBlendMcDepthTex != mcDepthTexId
                || lastAltitudeBlendDepthTex != dhDepthTexId) {
            lastAltitudeBlendSkyTex = skySnapshotTex;
            lastAltitudeBlendMcDepthTex = mcDepthTexId;
            lastAltitudeBlendDepthTex = dhDepthTexId;
            altitudeBlendSamplers = new SoulSamplerMap()
                    .set("SkySnapshotSampler", new SoulSampler(skySnapshotTex))
                    .set("DepthSampler", new SoulSampler(mcDepthTexId))
                    .set("DhDepthSampler", new SoulSampler(dhDepthTexId));
        }
        altitudeBlendFragment.setSamplerMap(altitudeBlendSamplers);

        // everything is saved and put back, soulshade keeps drawing after this
        dhPassGlState.capture();
        try {
            GL32C.glDisable(GL32C.GL_SCISSOR_TEST);
            GlStateManager._glBindFramebuffer(GL32C.GL_DRAW_FRAMEBUFFER, mainTarget.frameBufferId);
            // color only, the glow has its own pass
            GL32C.glDrawBuffers(GL32C.GL_COLOR_ATTACHMENT0);
            GL32C.glColorMaski(0, true, true, true, true);
            altitudeBlendFragment.shade();
        } finally {
            dhPassGlState.restore();
        }
    }

    // bloom gets drawn before the lods are in the frame, so stars and planets would glow straight trough lod mountains
    private static void occludeSkyBloomWithDh(){
        // no bloom attachment on the main target, nothing to mask
        int bloomAttachment = AttachmentProvider.getLocation("shade", "bloom");
        if (bloomAttachment <= 0) return;
        int bloomTexId = AttachmentProvider.getTextureId("shade", "bloom");
        if(bloomTexId <= 0) return;

        RenderTarget mainTarget = Minecraft.getInstance().getMainRenderTarget();
        int mcDepthTexId = mainTarget.getDepthTextureId();
        if (mainTarget.frameBufferId <= 0 || mcDepthTexId <= 0) return;

        SoulPostShader shader = SoulPostShaderStorage.get(CosmosMod.MODID, BLOOM_MASK_SHADER);
        if (shader == null || !shader.isValid()) return;

        if (bloomMaskFragment == null) {
            bloomMaskFragment = new Fragment();
            bloomMaskFragment.setFBOMode(false);
            bloomMaskFragment.setBlend(true).setBlendMode(SoulBlendMode.DEFAULT);
        }
        bloomMaskFragment.setShader(shader);
        uploadDhUniforms(bloomMaskUniforms);
        bloomMaskFragment.setUniformMap(bloomMaskUniforms);

        if(bloomMaskSamplers == null
                || lastBloomMaskMcDepthTex != mcDepthTexId
                || lastBloomMaskDepthTex != dhDepthTexId) {
            lastBloomMaskMcDepthTex = mcDepthTexId;
            lastBloomMaskDepthTex = dhDepthTexId;
            bloomMaskSamplers = new SoulSamplerMap()
                    .set("DepthSampler", new SoulSampler(mcDepthTexId))
                    .set("DhDepthSampler", new SoulSampler(dhDepthTexId));
        }
        bloomMaskFragment.setSamplerMap(bloomMaskSamplers);
        dhPassGlState.capture();
        try {
            GL32C.glDisable(GL32C.GL_SCISSOR_TEST);
            GlStateManager._glBindFramebuffer(GL32C.GL_DRAW_FRAMEBUFFER, mainTarget.frameBufferId);
            // only the glow attachment gets written here
            GL32C.glDrawBuffers(GL32C.GL_COLOR_ATTACHMENT0 + bloomAttachment);
            GL32C.glColorMaski(0, true, true, true, true);
            bloomMaskFragment.shade();
            if (!loggedFirstBloomOcclusion) {
                loggedFirstBloomOcclusion = true;
                CosmosMod.LOGGER.info("[DistantHorizonsCompat] Active DH sky-bloom occlusion pass (bloomAttachment={}, dhDepthTexId={}, reverseZ={})",
                        bloomAttachment, dhDepthTexId, dhReverseZ);
            }
        } finally {
            dhPassGlState.restore();
        }
    }

    public static void captureLodRender(Object renderParam) {
        if (!CosmosCompat.DistantHorizons || renderParam == null || shouldSkipLodRendering() || ShaderCompat.isRenderingShadowPass()) return;
        if (DistantHorizonsApi.isBroken()) return;

        // under a pack iris has its own copy of the lod depth, that one is what ends up in the frame
        boolean usingIrisDepth = false;
        int depthId = -1;
        if(ShaderCompat.isShaderPackInUse()){
            depthId = ShaderCompat.getIrisDhDepthTextureId();
            usingIrisDepth = depthId > 0 && GL32C.glIsTexture(depthId);
        }
        if (!usingIrisDepth) {
            depthId = DistantHorizonsApi.depthTextureId();
        }
        if (depthId <= 0 || !GL32C.glIsTexture(depthId)) return;

        if (!DistantHorizonsApi.readRenderParam(renderParam, projTmp, viewTmp, clipPlanes)) return;

        // a matrix that cant be inverted or came out as nan is skipped for this frame
        dhScreenToEyeMatrix.set(projTmp).mul(viewTmp);
        if(Math.abs(dhScreenToEyeMatrix.determinant()) < 1.0E-12f) return;
        dhScreenToEyeMatrix.invert();
        if(!Float.isFinite(dhScreenToEyeMatrix.m00()) || !Float.isFinite(dhScreenToEyeMatrix.m33())) return;

        if (usingIrisDepth) {
            // iris copies the depth over as plain forward z
            dhReverseZ = false;
            dhZeroToOne = false;
        } else {
            deriveDepthConvention(projTmp, clipPlanes[0], clipPlanes[1]);
        }

        dhDepthTexId = depthId;
        dhScreenToEyeMatrixValid = true;
        dhRenderedThisFrame = true;
        if (!loggedFirstLodCapture) {
            loggedFirstLodCapture = true;
            CosmosMod.LOGGER.info("[DistantHorizonsCompat] Captured DH LOD frame state (depthTexId={}, reverseZ={}, zeroToOne={}, lodDistBlocks={})",
                    dhDepthTexId, dhReverseZ, dhZeroToOne, readConfiguredLodDistanceBlocks());
        }
    }

    // older dh apis dont say which depth setup they use, but the projection has to match it. ndc z at distance d is -m22 + m32 / d,
    // the bigger of near / far tells forward from reverse z, the smaller one is -1 or 0 depending on the clip range
    private static void deriveDepthConvention(Matrix4f proj, float near, float far) {
        boolean plainPerspective = Math.abs(proj.m23() + 1f) < 1.0E-3f && near > 0f && far > near;
        if (!plainPerspective) {
            dhReverseZ = false;
            dhZeroToOne = false;
            return;
        }
        float ndcNear = -proj.m22() + proj.m32() / near;
        float ndcFar = -proj.m22() + proj.m32() / far;
        dhReverseZ = ndcNear > ndcFar;
        dhZeroToOne = Math.min(ndcNear, ndcFar) > -0.5f;
    }

    public static void syncDhOverridesForCurrentState(){
        if(!CosmosCompat.DistantHorizons || DistantHorizonsApi.isBroken()) return;
        Minecraft mc = Minecraft.getInstance();
        boolean hasLevel = mc.level != null;
        boolean inSpace = isInSpaceDimension();
        boolean submerged = mc.gameRenderer == null
                || mc.gameRenderer.getMainCamera().getFluidInCamera() != FogType.NONE;

        boolean shadersActive = ShaderCompat.isShaderPackInUse();
        // our atmosphere draws the fog on a planet without a pack, so dh fog goes off there (not in space, not submerged)
        boolean suppressFog = !shadersActive && hasLevel && !inSpace && SkySettings.skybox() && SkySettings.atmosphere() && !submerged;
        boolean suppressClouds = hasLevel && (inSpace || (SkySettings.skybox() && (!shadersActive || !SkySettings.atmosphere())));
        syncDhFog(suppressFog);
        syncDhClouds(suppressClouds);
    }

    // we draw atmosphere fog and clouds already, dh adding its own on top turned it into soup
    public static void syncDhFog(boolean suppressDhFog){
        if(!CosmosCompat.DistantHorizons || DistantHorizonsApi.isBroken()) return;
        if (appliedDhFogSuppress != null && appliedDhFogSuppress == suppressDhFog) return;
        if (!DistantHorizonsApi.setFogSuppressed(suppressDhFog)) return;

        appliedDhFogSuppress = suppressDhFog;
        CosmosMod.LOGGER.info("[DistantHorizonsCompat] DH fog API override -> {}",
                suppressDhFog ? "suppressed (Cosmic Horizons atmosphere active)" : "cleared (restored user DH fog)");
    }

    public static void syncDhClouds(boolean suppressDhClouds) {
        if(!CosmosCompat.DistantHorizons || DistantHorizonsApi.isBroken()) return;
        if (appliedDhCloudSuppress != null && appliedDhCloudSuppress == suppressDhClouds) return;
        if (!DistantHorizonsApi.setCloudsSuppressed(suppressDhClouds)) return;

        appliedDhCloudSuppress = suppressDhClouds;
        CosmosMod.LOGGER.info("[DistantHorizonsCompat] DH cloud API override -> {}",
                suppressDhClouds ? "suppressed (Cosmic Horizons sky active)" : "cleared (restored user DH clouds)");
    }

    public static void clearDhOverrides() {
        if(!CosmosCompat.DistantHorizons) return;
        if (Boolean.TRUE.equals(appliedDhFogSuppress)) {
            syncDhFog(false);
        }
        appliedDhFogSuppress = null;
        if(Boolean.TRUE.equals(appliedDhCloudSuppress)){
            syncDhClouds(false);
        }
        appliedDhCloudSuppress = null;
    }

    private static void forgetDhState() {
        clearDhOverrides();
        dhRenderedThisFrame = false;
        dhRenderedLastFrame = false;
        resetFrameState();
        lastBloomMaskMcDepthTex = -1;
        lastBloomMaskDepthTex = -1;
        bloomMaskSamplers = null;
        lastAltitudeBlendMcDepthTex = -1;
        lastAltitudeBlendDepthTex = -1;
        // gl can hand the same program id to a new program after a reload
        farFadeProgramId = -1;
        farFadeStartUniform = -1;
        farFadeEndUniform = -1;
    }

    public static void onReload() {
        forgetDhState();
        closeFragmentSafely(bloomMaskFragment);
        bloomMaskFragment = null;
        closeFragmentSafely(altitudeBlendFragment);
        altitudeBlendFragment = null;
        destroySkySnapshotBuffer();
    }

    @SubscribeEvent
    public static void onClientLogout(ClientPlayerNetworkEvent.LoggingOut event) {
        forgetDhState();
        destroySkySnapshotBuffer();
    }


    public static boolean hasActiveDepthThisFrame() {
        return CosmosCompat.DistantHorizons && dhRenderedThisFrame && dhScreenToEyeMatrixValid && dhDepthTexId > 0;
    }

    // the fog range asks this, one frame where dh skipped drawing shouldnt change it
    public static boolean hasRenderedRecently() {
        return CosmosCompat.DistantHorizons && (dhRenderedThisFrame || dhRenderedLastFrame);
    }

    public static int dhDepthTextureId() {
        return dhDepthTexId;
    }

    public static boolean isDhReverseZ(){
        return dhReverseZ;
    }

    public static boolean isDhZeroToOne() {
        return dhZeroToOne;
    }

    public static Matrix4f dhScreenToEyeMatrix(){
        return dhScreenToEyeMatrix;
    }

    public static float readConfiguredLodDistanceBlocks() {
        if (!CosmosCompat.DistantHorizons || DistantHorizonsApi.isBroken()) return 0f;

        // fog code asks this a lot, the dh config only gets read every half second
        long nowNanos = System.nanoTime();
        if (nowNanos - lastConfigReadNanos > CONFIG_REFRESH_NANOS) {
            lastConfigReadNanos = nowNanos;
            cachedLodDistanceBlocks = DistantHorizonsApi.configuredLodDistanceBlocks();
        }
        return cachedLodDistanceBlocks;
    }
}
