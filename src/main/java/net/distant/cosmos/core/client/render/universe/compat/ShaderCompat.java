package net.distant.cosmos.core.client.render.universe.compat;

import net.soul.shade.impl.client.compat.OculusCompat;
import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.PoseStack;
import net.distant.cosmos.CosmosCompat;
import net.distant.cosmos.CosmosMod;
import net.distant.cosmos.core.client.render.universe.MainRenderer;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.soul.shade.api.attachment.AttachmentProvider;
import net.soul.shade.api.sampler.SoulSampler;
import net.soul.shade.api.sampler.SoulSamplerMap;
import net.soul.shade.api.shader.post.Fragment;
import net.soul.shade.api.shader.post.SoulPostShader;
import net.soul.shade.api.state.SoulBlendMode;
import net.soul.shade.api.storage.shader.post.SoulPostShaderStorage;
import net.soul.shade.api.uniform.SoulUniformMap;
import net.soul.shade.impl.client.render.bloom.SoulBloomRenderer;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.joml.Vector4f;
import org.lwjgl.BufferUtils;
import org.lwjgl.opengl.GL33C;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.nio.ByteBuffer;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@OnlyIn(Dist.CLIENT)
@Mod.EventBusSubscriber(modid = CosmosMod.MODID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
public final class ShaderCompat {

    private static final String SKY_COMPOSITE_SHADER = "sky/compat/shader_sky_composite";
    private static final float[] ZERO_RGBA = {0f, 0f, 0f, 0f};
    private static final float[] ONE_DEPTH = {1f};
    // color on 0, glow on 2, slot 1 is off. the glow texture is attached to 2 in ensureSkyOverlayFbo
    private static final int[] SKY_FBO_DRAW_BUFFERS = {
            GL33C.GL_COLOR_ATTACHMENT0,
            GL33C.GL_NONE,
            GL33C.GL_COLOR_ATTACHMENT2
    };
    private static final Matrix4f IDENTITY_MAT = new Matrix4f();

    private static final Pattern SUN_POSITION_UNIFORM_PATTERN =
            Pattern.compile("\\buniform\\s+vec3\\s+sunPosition\\s*;");
    // complementary works out its sun vector from the time of day, wich cant follow the cosmos star
    private static final Pattern COMPLEMENTARY_GET_SUN_VECTOR_PATTERN =
            Pattern.compile("vec3\\s+GetSunVector\\s*\\(\\s*\\)\\s*\\{[^}]*sunRotationData[^}]*timeAngle[^}]*\\}", Pattern.DOTALL);
    // the pack's sky function, the sun / moon glare and the glow around the sun are all driven by its VdotS argument. its sun vector can never line up
    private static final Pattern COMPLEMENTARY_SKY_FUNCTION_PATTERN =
            Pattern.compile("(vec3\\s+GetSky\\s*\\(\\s*float\\s+VdotU\\s*,\\s*float\\s+VdotS\\s*,[^)]*\\)\\s*\\{)");
    //the check that draws the pack's own sun / moon disc
    private static final Pattern COMPLEMENTARY_PROCEDURAL_SUN_DISC_PATTERN =
            Pattern.compile("if\\s*\\(\\s*absVdotS\\s*>\\s*sunSizeFactor1\\s*\\)");

    private static boolean apiChecked;
    private static boolean apiBroken;
    private static Object irisApiInstance;
    private static Method isShaderPackInUseMethod;
    private static Method isRenderingShadowPassMethod;

    private static boolean capturedStateChecked;
    private static Object capturedStateInstance;
    private static Method capturedStateGetGbufferMvMethod;

    private static boolean pipelineChecked;
    private static Method irisGetPipelineManagerMethod;
    private static Method pipelineManagerGetPipelineMethod;
    private static Class<?> cachedPipelineClass;
    private static Field pipelineRenderTargetsField;
    private static Method renderTargetsGetDepthMethod;
    private static Method pipelineGetDhCompatMethod;
    private static Method dhCompatGetDepthTexMethod;
    private static Method dhCompatGetInstanceMethod;
    private static Method dhInternalGetSolidFbMethod;
    private static Method dhInternalCopyTranslucentsMethod;
    private static Method glFramebufferGetIdMethod;
    private static Method glFramebufferHasDepthMethod;

    private static final StackWalker STACK_WALKER = StackWalker.getInstance();

    private static int skyOverlayFbo = -1;
    private static int skyOverlayColorTex = -1;
    private static int skyOverlayBloomTex = -1;
    private static int skyOverlayDepthTex = -1;
    private static int skyOverlayWidth = -1;
    private static int skyOverlayHeight = -1;

    private static boolean drawingSkyOverlay;
    private static boolean inCosmosMainTargetPass;
    private static boolean bloomClearedThisFrame;
    private static boolean renderingHand;

    private static final GlStateSnapshot glStateBeforeSkyOverlay = new GlStateSnapshot();
    private static final GlStateSnapshot glStateBeforeSkyComposite = new GlStateSnapshot();
    private static final GlStateSnapshot glStateBeforeEntityOverlay=new GlStateSnapshot();

    private static Fragment skyCompositeFragment;
    private static final SoulUniformMap skyCompositeUniforms = new SoulUniformMap();
    private static SoulSamplerMap skyCompositeSamplers;
    private static int lastCompositeSkyTex = -1;
    private static int lastCompositeBloomTex = -1;
    private static int lastCompositeCosmosDepthTex = -1;
    private static int lastCompositeMcDepthTex=-1;
    private static int lastCompositeDhDepthTex = -1;

    private static boolean cosmosSunActive;
    private static boolean cosmosInSpace;
    private static boolean cosmosReplaceShaderSun;
    private static boolean cosmosReplaceShaderMoon;
    private static final Vector3f cosmosSunDirWorld = new Vector3f(0f, 1f, 0f);
    private static final Vector3f cosmosShadowLightDirWorld = new Vector3f(0f, 1f, 0f);
    private static float cosmosSunAngle = 0.25f;
    private static float cosmosShadowAngle = 0.25f;
    private static boolean cosmosIsDay = true;

    private static boolean loggedFirstActive;
    private static boolean loggedFirstComposite;
    private static boolean loggedApiFailure;
    private static boolean loggedFirstSunPatch;
    private static boolean loggedFirstSunDiscPatch;
    private static boolean loggedFirstSunGlowPatch;

    private ShaderCompat() {
    }

    // vanilla caches whats bound on units 0to11. if raw gl and that cache disagree afterwards, the next vanilla bind gets skipped as redundant
    // and iris trips over the same mismatch
    public static final class GlStateSnapshot {
        private static final int MAX_TRACKED_UNITS = 16;
        private static final int VANILLA_GLSM_UNITS = 12;

        private int drawFbo;
        private int readFbo;
        private final int[] viewport = new int[4];
        private boolean scissorEnabled;
        private final int[] scissorBox = new int[4];
        private boolean depthTest;
        private boolean depthMask;
        private int depthFunc;
        private boolean cullEnabled;
        private final ByteBuffer colorMaskBuffer = BufferUtils.createByteBuffer(4);
        private boolean colorR, colorG, colorB, colorA;
        private boolean blendEnabled;
        private int blendSrcRgb, blendDstRgb, blendSrcAlpha, blendDstAlpha;
        private int blendEqRgb, blendEqAlpha;
        private int program;
        private int vao;
        private int activeTexture;
        private final int[] boundTexture2d = new int[MAX_TRACKED_UNITS];
        private final int[] boundTextureCube = new int[MAX_TRACKED_UNITS];
        private final int[] boundSamplers = new int[MAX_TRACKED_UNITS];

        public void capture(){
            drawFbo = GL33C.glGetInteger(GL33C.GL_DRAW_FRAMEBUFFER_BINDING);
            readFbo = GL33C.glGetInteger(GL33C.GL_READ_FRAMEBUFFER_BINDING);
            GL33C.glGetIntegerv(GL33C.GL_VIEWPORT, viewport);
            scissorEnabled = GL33C.glIsEnabled(GL33C.GL_SCISSOR_TEST);
            GL33C.glGetIntegerv(GL33C.GL_SCISSOR_BOX, scissorBox);
            depthTest = GL33C.glIsEnabled(GL33C.GL_DEPTH_TEST);
            depthMask = GL33C.glGetBoolean(GL33C.GL_DEPTH_WRITEMASK);
            depthFunc = GL33C.glGetInteger(GL33C.GL_DEPTH_FUNC);
            cullEnabled = GL33C.glIsEnabled(GL33C.GL_CULL_FACE);

            colorMaskBuffer.clear();
            GL33C.glGetBooleanv(GL33C.GL_COLOR_WRITEMASK, colorMaskBuffer);
            colorR = colorMaskBuffer.get(0) != 0;
            colorG = colorMaskBuffer.get(1) != 0;
            colorB = colorMaskBuffer.get(2) != 0;
            colorA = colorMaskBuffer.get(3) != 0;

            blendEnabled = GL33C.glIsEnabled(GL33C.GL_BLEND);
            blendSrcRgb = GL33C.glGetInteger(GL33C.GL_BLEND_SRC_RGB);
            blendDstRgb = GL33C.glGetInteger(GL33C.GL_BLEND_DST_RGB);
            blendSrcAlpha = GL33C.glGetInteger(GL33C.GL_BLEND_SRC_ALPHA);
            blendDstAlpha = GL33C.glGetInteger(GL33C.GL_BLEND_DST_ALPHA);
            blendEqRgb = GL33C.glGetInteger(GL33C.GL_BLEND_EQUATION_RGB);
            blendEqAlpha = GL33C.glGetInteger(GL33C.GL_BLEND_EQUATION_ALPHA);

            program = GL33C.glGetInteger(GL33C.GL_CURRENT_PROGRAM);
            vao = GL33C.glGetInteger(GL33C.GL_VERTEX_ARRAY_BINDING);
            activeTexture = GL33C.glGetInteger(GL33C.GL_ACTIVE_TEXTURE);

            // glGetInteger only answers for the active unit, so walk them one by one and put the active one back after
            for(int unitIndex = 0; unitIndex < MAX_TRACKED_UNITS; unitIndex++){
                GL33C.glActiveTexture(GL33C.GL_TEXTURE0 + unitIndex);
                boundTexture2d[unitIndex]=GL33C.glGetInteger(GL33C.GL_TEXTURE_BINDING_2D);
                boundTextureCube[unitIndex] = GL33C.glGetInteger(GL33C.GL_TEXTURE_BINDING_CUBE_MAP);
                boundSamplers[unitIndex] = GL33C.glGetInteger(GL33C.GL_SAMPLER_BINDING);
            }
            GL33C.glActiveTexture(activeTexture);
        }

        public void restore() {
            GlStateManager._glBindFramebuffer(GL33C.GL_DRAW_FRAMEBUFFER, drawFbo);
            GlStateManager._glBindFramebuffer(GL33C.GL_READ_FRAMEBUFFER, readFbo);
            if (viewport[2] > 0 && viewport[3] > 0){
                GlStateManager._viewport(viewport[0], viewport[1], viewport[2], viewport[3]);
            }

            GL33C.glScissor(scissorBox[0], scissorBox[1], scissorBox[2], scissorBox[3]);
            if(scissorEnabled){
                GlStateManager._enableScissorTest();
                GL33C.glEnable(GL33C.GL_SCISSOR_TEST);
            } else {
                GlStateManager._disableScissorTest();
                GL33C.glDisable(GL33C.GL_SCISSOR_TEST);
            }

            if(depthTest) {
                RenderSystem.enableDepthTest();
                GL33C.glEnable(GL33C.GL_DEPTH_TEST);
            } else {
                RenderSystem.disableDepthTest();
                GL33C.glDisable(GL33C.GL_DEPTH_TEST);
            }
            RenderSystem.depthMask(depthMask);
            GL33C.glDepthMask(depthMask);
            if(depthFunc > 0){
                RenderSystem.depthFunc(depthFunc);
                GL33C.glDepthFunc(depthFunc);
            }

            if(cullEnabled) {
                RenderSystem.enableCull();
                GL33C.glEnable(GL33C.GL_CULL_FACE);
            }else {
                RenderSystem.disableCull();
                GL33C.glDisable(GL33C.GL_CULL_FACE);
            }

            RenderSystem.colorMask(colorR, colorG, colorB, colorA);
            GL33C.glColorMask(colorR, colorG, colorB, colorA);

            if (blendEnabled) {
                RenderSystem.enableBlend();
                GL33C.glEnable(GL33C.GL_BLEND);
            } else {
                RenderSystem.disableBlend();
                GL33C.glDisable(GL33C.GL_BLEND);
            }
            RenderSystem.blendFuncSeparate(blendSrcRgb, blendDstRgb, blendSrcAlpha, blendDstAlpha);
            GL33C.glBlendFuncSeparate(blendSrcRgb, blendDstRgb, blendSrcAlpha, blendDstAlpha);
            if(blendEqRgb > 0){
                RenderSystem.blendEquation(blendEqRgb);
                GL33C.glBlendEquationSeparate(blendEqRgb, blendEqAlpha > 0 ? blendEqAlpha : blendEqRgb);
            }

            // vanilla only tracks the first 12 units, the rest go straight to gl
            for(int unitIndex = 0; unitIndex < MAX_TRACKED_UNITS; unitIndex++) {
                int glUnit = GL33C.GL_TEXTURE0 + unitIndex;
                if(unitIndex < VANILLA_GLSM_UNITS) {
                    GlStateManager._activeTexture(glUnit);
                    GL33C.glActiveTexture(glUnit);
                    GlStateManager._bindTexture(boundTexture2d[unitIndex]);
                    GL33C.glBindTexture(GL33C.GL_TEXTURE_2D, boundTexture2d[unitIndex]);
                } else {
                    GL33C.glActiveTexture(glUnit);
                    GL33C.glBindTexture(GL33C.GL_TEXTURE_2D, boundTexture2d[unitIndex]);
                }
                GL33C.glBindTexture(GL33C.GL_TEXTURE_CUBE_MAP, boundTextureCube[unitIndex]);
                GL33C.glBindSampler(unitIndex, boundSamplers[unitIndex]);
            }

            int activeUnitSlot=activeTexture - GL33C.GL_TEXTURE0;
            if (activeUnitSlot >= 0 && activeUnitSlot < VANILLA_GLSM_UNITS) {
                GlStateManager._activeTexture(activeTexture);
            }
            GL33C.glActiveTexture(activeTexture);

            // vanilla keeps the last buffer it uploaded as bound, let it forget before we rebind the vao
            BufferUploader.reset();
            GL33C.glBindVertexArray(vao);
            GL33C.glUseProgram(program);
        }
    }

    public static boolean isOculusLoaded() {
        return CosmosCompat.Oculus;
    }

    public static boolean isEmbeddiumLoaded() {
        return CosmosCompat.Embeddium;
    }

    public static boolean isRenderingHand() {
        return renderingHand;
    }

    public static void setRenderingHand(boolean rendering){
        renderingHand = rendering;
    }

    public static boolean isShaderPackInUse() {
        if (!CosmosCompat.Oculus || apiBroken) return false;
        if (!ensureIrisApi()) return false;
        try {
            boolean packActive = Boolean.TRUE.equals(isShaderPackInUseMethod.invoke(irisApiInstance));
            if (packActive && !loggedFirstActive) {
                loggedFirstActive = true;
                CosmosMod.LOGGER.info("[ShaderCompat] Detected active Oculus/Iris shaderpack (embeddium={}, dh={})",
                        CosmosCompat.Embeddium, CosmosCompat.DistantHorizons);
            }
            return packActive;
        } catch(Throwable irisBreakage) {
            failApi(irisBreakage);
            return false;
        }
    }

    public static boolean isRenderingShadowPass() {
        if(!CosmosCompat.Oculus || apiBroken) return false;
        if (!ensureIrisApi()) return false;
        try {
            return Boolean.TRUE.equals(isRenderingShadowPassMethod.invoke(irisApiInstance));
        } catch (Throwable irisBreakage) {
            failApi(irisBreakage);
            return false;
        }
    }

    // called when a shader compiles, not per frame
    public static boolean isCalledFromIris() {
        if (!CosmosCompat.Oculus) return false;
        try {
            return STACK_WALKER.walk(frames -> frames
                    .limit(64)
                    .anyMatch(frame -> frame.getClassName().startsWith("net.irisshaders.iris.")));
        } catch(Throwable ignored) {
            return false;
        }
    }

    // string sniffing, these names only show up in pack sources or in what iris adds to them
    public static boolean isLikelyIrisShaderSource(String glslSource) {
        if(glslSource == null || glslSource.isEmpty()) return false;
        if (glslSource.contains("gl_FragData")
                || glslSource.contains("iris_")
                || glslSource.contains("IRIS_")
                || glslSource.contains("DRAWBUFFERS")
                || glslSource.contains("RENDERTARGETS")
                || glslSource.contains("colortex")
                || glslSource.contains("shadowtex")
                || glslSource.contains("depthtex")
                || glslSource.contains("gbufferModelView")
                || glslSource.contains("shadowModelView")
                || glslSource.contains("sunPosition")
                || glslSource.contains("mc_Entity")
                || glslSource.contains("at_tangent")
                || glslSource.contains("mc_midTexCoord")
                || glslSource.contains("#define MC_VERSION")) {
            return true;
        }
        int versionAt = glslSource.indexOf("#version");
        if(versionAt >= 0) {
            int versionLineEnd = glslSource.indexOf('\n', versionAt);
            String versionLine = versionLineEnd > versionAt ? glslSource.substring(versionAt, versionLineEnd) : glslSource.substring(versionAt);
            if(versionLine.contains("compatibility")) {
                return true;
            }
        }
        return false;
    }

    // befor iris builds the shadow maps, else the shadows lag a frame behind the sun
    public static void updateCosmosSunState(float partialTick) {
        if(!isShaderPackInUse()) {
            clearCosmosSunState();
            return;
        }
        MainRenderer.resolveShaderSunState(partialTick);
    }

    public static void clearCosmosSunState() {
        cosmosSunActive = false;
        cosmosInSpace = false;
        cosmosReplaceShaderSun = false;
        cosmosReplaceShaderMoon = false;
    }

    public static void applyResolvedPlanetSun(Vector3f sunDirWorld, boolean hasStar, boolean hasMoon) {
        if(!hasStar || sunDirWorld == null || sunDirWorld.lengthSquared() < 1.0E-6f) {
            clearCosmosSunState();
            return;
        }
        cosmosSunDirWorld.set(sunDirWorld).normalize();
        cosmosInSpace = false;
        cosmosSunActive = true;
        cosmosReplaceShaderSun = true;
        cosmosReplaceShaderMoon = hasMoon;

        // 0 = sunrise, 0.25 noon, 0.5 sunset, 0.75 midnight
        float sunHeightWorld = Mth.clamp(cosmosSunDirWorld.y, -1f, 1f);
        float sunElevation = (float) (Math.asin(sunHeightWorld) / (2.0 * Math.PI));
        float dayAngle;
        // height alone is the same in the morning and the evening, the sign of x says which side the sun is on
        if(cosmosSunDirWorld.x >= 0f) {
            dayAngle = sunElevation >= 0f ? sunElevation : 1f + sunElevation;
        }else{
            dayAngle = 0.5f - sunElevation;
        }
        dayAngle = dayAngle - (float) Math.floor(dayAngle);
        cosmosSunAngle = dayAngle;
        cosmosIsDay = dayAngle <= 0.5f;
        // at night the shadow light is the opposite of the sun dir, the angle wraps back into the day range to match
        cosmosShadowAngle = cosmosIsDay ? dayAngle : (dayAngle - 0.5f);

        if(cosmosIsDay) {
            cosmosShadowLightDirWorld.set(cosmosSunDirWorld);
        } else {
            cosmosShadowLightDirWorld.set(cosmosSunDirWorld).negate();
        }
    }

    public static void applyResolvedSpaceSun(Vector3f starDirLocal){
        if (starDirLocal == null || starDirLocal.lengthSquared() < 1.0E-6f) {
            clearCosmosSunState();
            return;
        }
        cosmosSunDirWorld.set(starDirLocal).normalize();
        cosmosShadowLightDirWorld.set(cosmosSunDirWorld);
        cosmosInSpace = true;
        cosmosSunActive = true;
        cosmosReplaceShaderSun = true;
        cosmosReplaceShaderMoon = true;
        // pinned to noon in space, the sunset tint on the ship looked off up there
        cosmosSunAngle = 0.25f;
        cosmosShadowAngle = 0.25f;
        cosmosIsDay = true;
    }

    public static boolean isCosmosSunActive() {
        return cosmosSunActive && isShaderPackInUse();
    }

    public static boolean isCosmosSunInSpace() {
        return cosmosSunActive && cosmosInSpace;
    }

    public static boolean shouldReplaceShaderSun() {
        return cosmosSunActive && cosmosReplaceShaderSun && isShaderPackInUse();
    }

    public static boolean shouldReplaceShaderMoon() {
        return cosmosSunActive && cosmosReplaceShaderMoon && isShaderPackInUse();
    }

    public static float getCosmosSunAngle() {
        return cosmosSunAngle;
    }

    public static float getCosmosShadowAngle(){
        return cosmosShadowAngle;
    }


    public static boolean isCosmosDay() {
        return cosmosIsDay;
    }

    public static Vector4f computeCelestialPositionInWorldSpace(float celestialDistance) {
        if (!isCosmosSunActive()) return null;
        return new Vector4f(
                cosmosSunDirWorld.x * celestialDistance,
                cosmosSunDirWorld.y * celestialDistance,
                cosmosSunDirWorld.z * celestialDistance,
                0f
        );
    }


    public static Vector4f computeCelestialPosition(float celestialDistance) {
        if(!isCosmosSunActive()) return null;
        Matrix4f gbufferMv = getIrisGbufferModelView();
        if (gbufferMv == null) return null;
        Vector4f celestialPos = new Vector4f(
                cosmosSunDirWorld.x * celestialDistance,
                cosmosSunDirWorld.y * celestialDistance,
                cosmosSunDirWorld.z * celestialDistance,
                0f
        );
        // iris wants this one in view space, the world space version is right above
        gbufferMv.transform(celestialPos);
        return celestialPos;
    }

    public static boolean applyShadowBaselineModelViewMatrix(PoseStack shadowMatrixStack) {
        if(!isCosmosSunActive() || shadowMatrixStack == null) return false;
        float shadowLightX = cosmosShadowLightDirWorld.x;
        float shadowLightY = cosmosShadowLightDirWorld.y;
        float shadowLightZ = cosmosShadowLightDirWorld.z;
        float shadowLightLengthSq = shadowLightX * shadowLightX + shadowLightY * shadowLightY + shadowLightZ * shadowLightZ;
        if (shadowLightLengthSq < 1.0E-6f) return false;
        float shadowLightInvLength = 1.0f / (float) Math.sqrt(shadowLightLengthSq);
        shadowLightX *= shadowLightInvLength;
        shadowLightY *= shadowLightInvLength;
        shadowLightZ *= shadowLightInvLength;

        // up is -z unless the light runs almost along z, then it flips to y or the look at gets degenerate
        float upX = 0f;
        float upY = Math.abs(shadowLightZ) < 0.99f ? 0f : 1f;
        float upZ = Math.abs(shadowLightZ) < 0.99f ? -1f : 0f;

        PoseStack.Pose shadowPose = shadowMatrixStack.last();
        // camera sits 100 out along the light dir and looks at the origin
        shadowPose.pose().setLookAt(shadowLightX * 100.0f, shadowLightY * 100.0f, shadowLightZ * 100.0f, 0f, 0f, 0f, upX, upY, upZ);
        shadowPose.normal().set(shadowPose.pose());
        return true;
    }

    // the pack files on disk are never changed, only the source string iris is about to compile
    public static String patchShaderpackGlsl(String glslSource, boolean isFragment) {
        if (glslSource == null || glslSource.isEmpty()) return glslSource;
        String patchedSource = glslSource;
        // GetSunVector gets swapped for the sunPosition uniform, iris fills that from the cosmos star (OculusCelestialUniformsMixin)
        if (patchedSource.contains("GetSunVector") && patchedSource.contains("sunRotationData") && patchedSource.contains("timeAngle")) {
            Matcher sunVectorMatch = COMPLEMENTARY_GET_SUN_VECTOR_PATTERN.matcher(patchedSource);
            if(sunVectorMatch.find()) {
                boolean packDeclaresSunPosition = SUN_POSITION_UNIFORM_PATTERN.matcher(patchedSource).find();
                String cosmosSunVectorCode = (packDeclaresSunPosition ? "" : "uniform vec3 sunPosition;\n")
                        + "vec3 GetSunVector() {\n"
                        + "    float cosmosSunLen = length(sunPosition);\n"
                        + "    return cosmosSunLen > 1e-4 ? (sunPosition / cosmosSunLen) : vec3(0.0, 1.0, 0.0);\n"
                        + "}";
                patchedSource = sunVectorMatch.replaceFirst(Matcher.quoteReplacement(cosmosSunVectorCode));
                if(!loggedFirstSunPatch) {
                    loggedFirstSunPatch = true;
                    CosmosMod.LOGGER.info("[ShaderCompat] Patched shaderpack GetSunVector() in memory to track Cosmic Horizons' 3D star");
                }
            }
        }

        // 'false &&' instead of cutting the if out, that way the braces and else branches stay valid
        if (isFragment && patchedSource.contains("absVdotS") && patchedSource.contains("sunSizeFactor1")) {
            Matcher discMatcher = COMPLEMENTARY_PROCEDURAL_SUN_DISC_PATTERN.matcher(patchedSource);
            if(discMatcher.find()) {
                patchedSource = discMatcher.replaceFirst("if (false && (absVdotS > sunSizeFactor1))");
                if (!loggedFirstSunDiscPatch){
                    loggedFirstSunDiscPatch = true;
                    CosmosMod.LOGGER.info("[ShaderCompat] Disabled procedural shader sun/moon disc in memory in favor of Cosmic Horizons' 3D star");
                }
            }
        }

        // VdotS = -1 puts the sun behind the sky function so no glow gets drawn around it
        if (isFragment && patchedSource.contains("GetSky") && patchedSource.contains("VdotS")){
            Matcher skyMatcher = COMPLEMENTARY_SKY_FUNCTION_PATTERN.matcher(patchedSource);
            if(skyMatcher.find()) {
                String signatureWithoutGlow = skyMatcher.group(1) + " VdotS = -1.0;" + (skyMatcher.group(1).contains("doGlare") ? " doGlare = false;" : "");
                patchedSource = skyMatcher.replaceFirst(Matcher.quoteReplacement(signatureWithoutGlow));
                if (!loggedFirstSunGlowPatch) {
                    loggedFirstSunGlowPatch = true;
                    CosmosMod.LOGGER.info("[ShaderCompat] Switched off the shaderpack sun glow in memory");
                }
            }
        }

        return patchedSource;
    }

    public static boolean isDrawingSkyOverlay() {
        return drawingSkyOverlay;
    }

    public static int activeOverlayColorTextureId() {
        return skyOverlayColorTex;
    }

    public static boolean isInCosmosMainTargetPass() {
        return inCosmosMainTargetPass;
    }

    public static void beginFrame() {
        bloomClearedThisFrame = false;
    }

    // under a pack the scene depth sits in iris's own target, vanilla's main target otherwise
    public static int getSceneDepthTextureId() {
        if (isShaderPackInUse()){
            int irisDepth=queryIrisSceneDepthTexture();
            if (irisDepth > 0 && GL33C.glIsTexture(irisDepth)) {
                return irisDepth;
            }
        }
        RenderTarget mcMainTarget = Minecraft.getInstance().getMainRenderTarget();
        return mcMainTarget != null ? mcMainTarget.getDepthTextureId() : -1;
    }

    public static int getIrisDhDepthTextureId() {
        if(!CosmosCompat.DistantHorizons || !isShaderPackInUse()) return -1;
        Object pipeline = getActiveIrisPipeline();
        if(pipeline == null) return -1;
        try {
            ensurePipelineReflection(pipeline);
            if(pipelineGetDhCompatMethod == null) return -1;
            Object dhCompat = pipelineGetDhCompatMethod.invoke(pipeline);
            if (dhCompat == null) return -1;
            if(dhCompatGetDepthTexMethod == null) {
                dhCompatGetDepthTexMethod = dhCompat.getClass().getMethod("getDepthTex");
            }
            Object depthTexIdBoxed = dhCompatGetDepthTexMethod.invoke(dhCompat);
            if(depthTexIdBoxed instanceof Number boxedNumber) {
                int dhDepthId = boxedNumber.intValue();
                if(dhDepthId > 0 && GL33C.glIsTexture(dhDepthId)) {
                    return dhDepthId;
                }
            }
        } catch (Throwable ignored) {
        }
        return -1;
    }

    // if dh doesnt draw, iris keeps the lod depth from the last frame it did, and that old depth punches holes in the sky
    public static void clearIrisDhDepth() {
        if (!CosmosCompat.DistantHorizons || !isShaderPackInUse() || isRenderingShadowPass()) return;
        Object pipeline = getActiveIrisPipeline();
        if(pipeline == null) return;
        RenderTarget mcMainTarget = Minecraft.getInstance().getMainRenderTarget();
        if (mcMainTarget == null || mcMainTarget.width <= 0 || mcMainTarget.height <= 0) return;

        try {
            ensurePipelineReflection(pipeline);
            if (pipelineGetDhCompatMethod == null) return;
            Object dhCompat = pipelineGetDhCompatMethod.invoke(pipeline);
            if (dhCompat == null) return;

            if(dhCompatGetInstanceMethod == null) {
                dhCompatGetInstanceMethod = dhCompat.getClass().getMethod("getInstance");
            }
            Object dhInternalRenderer = dhCompatGetInstanceMethod.invoke(dhCompat);
            if(dhInternalRenderer == null) return;

            if (dhInternalGetSolidFbMethod == null) {
                dhInternalGetSolidFbMethod = dhInternalRenderer.getClass().getMethod("getSolidFB");
                dhInternalCopyTranslucentsMethod = dhInternalRenderer.getClass().getMethod("copyTranslucents", int.class, int.class);
            }
            Object solidFb = dhInternalGetSolidFbMethod.invoke(dhInternalRenderer);
            if(solidFb == null) return;

            if(glFramebufferGetIdMethod == null) {
                glFramebufferGetIdMethod = solidFb.getClass().getMethod("getId");
                glFramebufferHasDepthMethod = solidFb.getClass().getMethod("hasDepthAttachment");
            }
            if(!Boolean.TRUE.equals(glFramebufferHasDepthMethod.invoke(solidFb))) return;
            Object solidFbIdBoxed = glFramebufferGetIdMethod.invoke(solidFb);
            if(!(solidFbIdBoxed instanceof Number boxedNumber)) return;
            int solidFbId = boxedNumber.intValue();
            if(solidFbId <= 0) return;

            // scissor and the depth mask would block the clear, both come back in the finally
            int prevDrawFbo = GL33C.glGetInteger(GL33C.GL_DRAW_FRAMEBUFFER_BINDING);
            int prevReadFbo = GL33C.glGetInteger(GL33C.GL_READ_FRAMEBUFFER_BINDING);
            boolean wasScissor = GL33C.glIsEnabled(GL33C.GL_SCISSOR_TEST);
            boolean wasDepthMask = GL33C.glGetBoolean(GL33C.GL_DEPTH_WRITEMASK);
            try {
                if (wasScissor) GL33C.glDisable(GL33C.GL_SCISSOR_TEST);
                GL33C.glDepthMask(true);
                GlStateManager._glBindFramebuffer(GL33C.GL_DRAW_FRAMEBUFFER, solidFbId);
                GL33C.glClearDepth(1.0);
                GL33C.glClear(GL33C.GL_DEPTH_BUFFER_BIT);
                dhInternalCopyTranslucentsMethod.invoke(dhInternalRenderer, mcMainTarget.width, mcMainTarget.height);
            } finally {
                GL33C.glDepthMask(wasDepthMask);
                if (wasScissor) GL33C.glEnable(GL33C.GL_SCISSOR_TEST);
                GlStateManager._glBindFramebuffer(GL33C.GL_DRAW_FRAMEBUFFER, prevDrawFbo);
                GlStateManager._glBindFramebuffer(GL33C.GL_READ_FRAMEBUFFER, prevReadFbo);
            }
        } catch(Throwable ignored) {
        }
    }

    public static int getActiveDhDepthTextureId(){
        if (!CosmosCompat.DistantHorizons || DistantHorizonsCompat.shouldSkipLodRendering()) return -1;
        if(DistantHorizonsCompat.hasActiveDepthThisFrame()) {
            int dhDepthCandidateId = DistantHorizonsCompat.dhDepthTextureId();
            if (dhDepthCandidateId > 0 && GL33C.glIsTexture(dhDepthCandidateId)) return dhDepthCandidateId;
        }
        return -1;
    }

    // own fbo so we cant scribble into the pack's buffers
    public static boolean beginSkyOverlayPass(){
        RenderTarget mcMainTarget = Minecraft.getInstance().getMainRenderTarget();
        if (mcMainTarget == null || mcMainTarget.width <= 0 || mcMainTarget.height <= 0) return false;
        if (!ensureSkyOverlayFbo(mcMainTarget.width, mcMainTarget.height)) return false;

        glStateBeforeSkyOverlay.capture();

        if(glStateBeforeSkyOverlay.scissorEnabled) GL33C.glDisable(GL33C.GL_SCISSOR_TEST);
        GlStateManager._glBindFramebuffer(GL33C.GL_FRAMEBUFFER, skyOverlayFbo);
        GlStateManager._viewport(0, 0, skyOverlayWidth, skyOverlayHeight);
        GL33C.glDrawBuffers(SKY_FBO_DRAW_BUFFERS);
        RenderSystem.colorMask(true, true, true, true);
        GL33C.glColorMask(true, true, true, true);
        RenderSystem.depthMask(true);
        GL33C.glDepthMask(true);
        // only attachments 0 and 2 exist in this fbo
        GL33C.glClearBufferfv(GL33C.GL_COLOR, 0, ZERO_RGBA);
        GL33C.glClearBufferfv(GL33C.GL_COLOR, 2, ZERO_RGBA);
        GL33C.glClearBufferfv(GL33C.GL_DEPTH, 0, ONE_DEPTH);

        drawingSkyOverlay = true;
        return true;
    }

    public static void endSkyOverlayPass() {
        if (!drawingSkyOverlay) return;
        drawingSkyOverlay = false;
        glStateBeforeSkyOverlay.restore();
    }

    // premultiplied blend, pack sky shows through wherever our alpha is 0
    public static void compositeSkyOverlayToMainTarget(boolean replaceSky, float spaceReveal) {
        if(skyOverlayColorTex <= 0 || skyOverlayBloomTex <= 0 || skyOverlayDepthTex <= 0) return;


        RenderTarget mcMainTarget = Minecraft.getInstance().getMainRenderTarget();
        if(mcMainTarget == null || mcMainTarget.frameBufferId <= 0) return;
        int mcDepthTexId = getSceneDepthTextureId();
        if (mcDepthTexId <= 0) return;
        SoulPostShader compositeShader = SoulPostShaderStorage.get(CosmosMod.MODID, SKY_COMPOSITE_SHADER);
        if (compositeShader == null || !compositeShader.isValid()) return;

        int dhDepthTexId = getActiveDhDepthTextureId();
        boolean dhActive = dhDepthTexId > 0 && DistantHorizonsCompat.hasActiveDepthThisFrame();
        // no dh = the vanilla depth goes in the dh slot, so the sampler is never empty
        int boundDhDepth = dhActive ? dhDepthTexId : mcDepthTexId;
        // under a pack the dh depth is iris's copy, plain forward z. only the raw dh texture can be reverse z
        boolean useDhReverseZ = dhActive && !isShaderPackInUse() && DistantHorizonsCompat.isDhReverseZ();
        boolean useDhZeroToOne = dhActive && !isShaderPackInUse() && DistantHorizonsCompat.isDhZeroToOne();

        if(skyCompositeFragment == null) {
            skyCompositeFragment = new Fragment();
            skyCompositeFragment.setFBOMode(false);
            skyCompositeFragment.setBlend(true).setBlendMode(
                    SoulBlendMode.custom(GL33C.GL_FUNC_ADD, GL33C.GL_ONE, GL33C.GL_ONE_MINUS_SRC_ALPHA, GL33C.GL_ZERO, GL33C.GL_ONE));
        }
        skyCompositeFragment.setShader(compositeShader);
        skyCompositeUniforms.setInt("SkyMode", replaceSky ? 1 : 0);
        skyCompositeUniforms.setFloat("SpaceReveal", Mth.clamp(spaceReveal, 0f, 1f));
        skyCompositeUniforms.setInt("DhEnabled", dhActive ? 1 : 0);
        skyCompositeUniforms.setInt("DhReverseZ", useDhReverseZ ? 1 : 0);
        skyCompositeUniforms.setInt("DhZeroToOne", useDhZeroToOne ? 1 : 0);
        skyCompositeUniforms.setFloat("DhLodVisibility", dhActive ? Mth.clamp(DistantHorizonsCompat.dhLodVisibility(), 0f, 1f) : 1f);
        skyCompositeUniforms.setFloat("DhHorizonDirectionY", dhActive ? DistantHorizonsCompat.dhHorizonDirectionY() : 1f);
        skyCompositeUniforms.setFloat("DhHorizonHideAmount", dhActive ? DistantHorizonsCompat.dhHorizonHideAmount() : 0f);
        skyCompositeUniforms.setMat4("DhScreenToEyeMatrix", dhActive ? DistantHorizonsCompat.dhScreenToEyeMatrix() : IDENTITY_MAT);
        skyCompositeFragment.setUniformMap(skyCompositeUniforms);
        if (!loggedFirstComposite) {
            loggedFirstComposite = true;
            CosmosMod.LOGGER.info("[ShaderCompat] Active sky composite (replaceSky={}, spaceReveal={}, dhActive={}, dhDepthTex={}, dhReverseZ={})",
                    replaceSky, spaceReveal, dhActive, dhDepthTexId, useDhReverseZ);
        }

        if (skyCompositeSamplers == null
                || lastCompositeSkyTex != skyOverlayColorTex
                || lastCompositeBloomTex != skyOverlayBloomTex
                || lastCompositeCosmosDepthTex != skyOverlayDepthTex
                || lastCompositeMcDepthTex != mcDepthTexId
                || lastCompositeDhDepthTex != boundDhDepth){
            lastCompositeSkyTex = skyOverlayColorTex;
            lastCompositeBloomTex = skyOverlayBloomTex;
            lastCompositeCosmosDepthTex = skyOverlayDepthTex;
            lastCompositeMcDepthTex=mcDepthTexId;
            lastCompositeDhDepthTex = boundDhDepth;
            skyCompositeSamplers = new SoulSamplerMap()
                    .set("CosmosSkySampler", new SoulSampler(skyOverlayColorTex))
                    .set("CosmosBloomSampler", new SoulSampler(skyOverlayBloomTex))
                    .set("CosmosDepthSampler", new SoulSampler(skyOverlayDepthTex))
                    .set("DepthSampler", new SoulSampler(mcDepthTexId))
                    .set("DhDepthSampler", new SoulSampler(boundDhDepth));
        }
        skyCompositeFragment.setSamplerMap(skyCompositeSamplers);

        glStateBeforeSkyComposite.capture();
        // soulshade forces a single draw buffer under a pack, this marks the pass as ours so the bloom attachment stays usable
        inCosmosMainTargetPass = true;
        OculusCompat.beginExternalMainTargetPass();
        try {
            if (glStateBeforeSkyComposite.scissorEnabled) GL33C.glDisable(GL33C.GL_SCISSOR_TEST);
            GlStateManager._glBindFramebuffer(GL33C.GL_FRAMEBUFFER, mcMainTarget.frameBufferId);
            GlStateManager._viewport(0, 0, mcMainTarget.width, mcMainTarget.height);
            applyMainTargetColorAndBloomBuffers();
            clearMainTargetBloomOnce();
            RenderSystem.colorMask(true, true, true, true);
            GL33C.glColorMask(true, true, true, true);
            skyCompositeFragment.shade();
        } finally {
            inCosmosMainTargetPass = false;
            OculusCompat.endExternalMainTargetPass();
            GlStateManager._glBindFramebuffer(GL33C.GL_FRAMEBUFFER, mcMainTarget.frameBufferId);
            GL33C.glDrawBuffers(GL33C.GL_COLOR_ATTACHMENT0);
            glStateBeforeSkyComposite.restore();
        }
    }

    public static boolean beginEntityOverlayPass() {
        RenderTarget mcMainTarget = Minecraft.getInstance().getMainRenderTarget();
        if (mcMainTarget == null || mcMainTarget.frameBufferId <= 0) return false;

        glStateBeforeEntityOverlay.capture();

        if(glStateBeforeEntityOverlay.scissorEnabled) GL33C.glDisable(GL33C.GL_SCISSOR_TEST);
        GlStateManager._glBindFramebuffer(GL33C.GL_FRAMEBUFFER, mcMainTarget.frameBufferId);
        GlStateManager._viewport(0, 0, mcMainTarget.width, mcMainTarget.height);
        applyMainTargetColorAndBloomBuffers();
        clearMainTargetBloomOnce();
        RenderSystem.colorMask(true, true, true, true);
        GL33C.glColorMask(true, true, true, true);
        inCosmosMainTargetPass = true;
        OculusCompat.beginExternalMainTargetPass();
        return true;
    }

    public static void endEntityOverlayPass(boolean flushBloom) {
        RenderTarget mcMainTarget = Minecraft.getInstance().getMainRenderTarget();
        try {
            if(mcMainTarget != null && mcMainTarget.frameBufferId > 0) {
                GlStateManager._glBindFramebuffer(GL33C.GL_FRAMEBUFFER, mcMainTarget.frameBufferId);
                GlStateManager._viewport(0, 0, mcMainTarget.width, mcMainTarget.height);
                GL33C.glDrawBuffers(GL33C.GL_COLOR_ATTACHMENT0);
            }
            SoulBloomRenderer.forceUnbind();
        } finally {
            inCosmosMainTargetPass = false;
            OculusCompat.endExternalMainTargetPass();
            if(mcMainTarget != null && mcMainTarget.frameBufferId > 0) {
                GlStateManager._glBindFramebuffer(GL33C.GL_FRAMEBUFFER, mcMainTarget.frameBufferId);
                GL33C.glDrawBuffers(GL33C.GL_COLOR_ATTACHMENT0);
            }
            glStateBeforeEntityOverlay.restore();
        }
    }

    private static void applyMainTargetColorAndBloomBuffers() {
        int bloomAttachment = AttachmentProvider.getLocation("shade", "bloom");
        int bloomTex = bloomAttachment > 0 ? AttachmentProvider.getTextureId("shade", "bloom") : -1;
        if(bloomAttachment > 0 && bloomTex > 0) {
            // buffers between color 0 and the bloom slot stay off, only color and glow get written
            int[] drawBufferList = new int[bloomAttachment + 1];
            drawBufferList[0] = GL33C.GL_COLOR_ATTACHMENT0;
            for(int i = 1; i < bloomAttachment; i++) {
                drawBufferList[i] = GL33C.GL_NONE;
            }
            drawBufferList[bloomAttachment] = GL33C.GL_COLOR_ATTACHMENT0 + bloomAttachment;
            GL33C.glDrawBuffers(drawBufferList);
        } else {
            GL33C.glDrawBuffers(GL33C.GL_COLOR_ATTACHMENT0);
        }
    }

    private static void clearMainTargetBloomOnce(){
        // the first overlay of the frame wipes the glow attachment, later ones draw on top of it
        if(bloomClearedThisFrame) return;
        bloomClearedThisFrame = true;
        int bloomAttachment = AttachmentProvider.getLocation("shade", "bloom");
        int bloomTex = bloomAttachment > 0 ? AttachmentProvider.getTextureId("shade", "bloom") : -1;
        if (bloomAttachment > 0 && bloomTex > 0) {
            GL33C.glColorMaski(bloomAttachment, true, true, true, true);
            GL33C.glClearBufferfv(GL33C.GL_COLOR, bloomAttachment, ZERO_RGBA);
        }
    }

    private static boolean ensureSkyOverlayFbo(int width, int height){
        if(skyOverlayFbo > 0 && skyOverlayColorTex > 0 && skyOverlayBloomTex > 0 && skyOverlayDepthTex > 0
                && skyOverlayWidth == width && skyOverlayHeight == height) {
            return true;
        }
        destroySkyOverlayFbo();

        int prevDrawFbo = GL33C.glGetInteger(GL33C.GL_DRAW_FRAMEBUFFER_BINDING);
        int prevActiveUnit = GL33C.glGetInteger(GL33C.GL_ACTIVE_TEXTURE);
        int prevTex = GL33C.glGetInteger(GL33C.GL_TEXTURE_BINDING_2D);
        try {
            skyOverlayColorTex = createColorTexture(width, height);
            skyOverlayBloomTex = createColorTexture(width, height);
            skyOverlayDepthTex = createDepthTexture(width, height);

            skyOverlayFbo = GL33C.glGenFramebuffers();
            GlStateManager._glBindFramebuffer(GL33C.GL_DRAW_FRAMEBUFFER, skyOverlayFbo);
            GL33C.glFramebufferTexture2D(GL33C.GL_DRAW_FRAMEBUFFER, GL33C.GL_COLOR_ATTACHMENT0, GL33C.GL_TEXTURE_2D, skyOverlayColorTex, 0);
            GL33C.glFramebufferTexture2D(GL33C.GL_DRAW_FRAMEBUFFER, GL33C.GL_COLOR_ATTACHMENT2, GL33C.GL_TEXTURE_2D, skyOverlayBloomTex, 0);
            GL33C.glFramebufferTexture2D(GL33C.GL_DRAW_FRAMEBUFFER, GL33C.GL_DEPTH_ATTACHMENT, GL33C.GL_TEXTURE_2D, skyOverlayDepthTex, 0);
            GL33C.glDrawBuffers(SKY_FBO_DRAW_BUFFERS);
            if(GL33C.glCheckFramebufferStatus(GL33C.GL_DRAW_FRAMEBUFFER) != GL33C.GL_FRAMEBUFFER_COMPLETE) {
                destroySkyOverlayFbo();
                return false;
            }
            skyOverlayWidth = width;
            skyOverlayHeight = height;
            return true;
        } finally {
            GL33C.glActiveTexture(prevActiveUnit);
            GL33C.glBindTexture(GL33C.GL_TEXTURE_2D, prevTex);
            GlStateManager._glBindFramebuffer(GL33C.GL_DRAW_FRAMEBUFFER, prevDrawFbo);
        }
    }

    // 16f so hdr stars and glow dont clip before the composite
    private static int createColorTexture(int width, int height) {
        int newTexture = GL33C.glGenTextures();
        GL33C.glBindTexture(GL33C.GL_TEXTURE_2D, newTexture);
        GL33C.glTexImage2D(GL33C.GL_TEXTURE_2D, 0, GL33C.GL_RGBA16F, width, height, 0, GL33C.GL_RGBA, GL33C.GL_FLOAT, (ByteBuffer) null);
        GL33C.glTexParameteri(GL33C.GL_TEXTURE_2D, GL33C.GL_TEXTURE_MIN_FILTER, GL33C.GL_NEAREST);
        GL33C.glTexParameteri(GL33C.GL_TEXTURE_2D, GL33C.GL_TEXTURE_MAG_FILTER, GL33C.GL_NEAREST);
        GL33C.glTexParameteri(GL33C.GL_TEXTURE_2D, GL33C.GL_TEXTURE_WRAP_S, GL33C.GL_CLAMP_TO_EDGE);
        GL33C.glTexParameteri(GL33C.GL_TEXTURE_2D, GL33C.GL_TEXTURE_WRAP_T, GL33C.GL_CLAMP_TO_EDGE);
        return newTexture;
    }

    private static int createDepthTexture(int width, int height) {
        int newTexture = GL33C.glGenTextures();
        GL33C.glBindTexture(GL33C.GL_TEXTURE_2D, newTexture);
        GL33C.glTexImage2D(GL33C.GL_TEXTURE_2D, 0, GL33C.GL_DEPTH_COMPONENT24, width, height, 0, GL33C.GL_DEPTH_COMPONENT, GL33C.GL_UNSIGNED_INT, (ByteBuffer) null);
        GL33C.glTexParameteri(GL33C.GL_TEXTURE_2D, GL33C.GL_TEXTURE_MIN_FILTER, GL33C.GL_NEAREST);
        GL33C.glTexParameteri(GL33C.GL_TEXTURE_2D, GL33C.GL_TEXTURE_MAG_FILTER, GL33C.GL_NEAREST);
        GL33C.glTexParameteri(GL33C.GL_TEXTURE_2D, GL33C.GL_TEXTURE_WRAP_S, GL33C.GL_CLAMP_TO_EDGE);
        GL33C.glTexParameteri(GL33C.GL_TEXTURE_2D, GL33C.GL_TEXTURE_WRAP_T, GL33C.GL_CLAMP_TO_EDGE);
        return newTexture;
    }

    private static void destroySkyOverlayFbo() {
        int staleFbo = skyOverlayFbo;
        int staleColorTex = skyOverlayColorTex;
        int staleBloomTex = skyOverlayBloomTex;
        int staleDepthTex = skyOverlayDepthTex;
        skyOverlayFbo = -1;
        skyOverlayColorTex = -1;
        skyOverlayBloomTex = -1;
        skyOverlayDepthTex = -1;
        skyOverlayWidth = -1;
        skyOverlayHeight = -1;
        lastCompositeSkyTex = -1;
        lastCompositeBloomTex = -1;
        lastCompositeCosmosDepthTex = -1;
        skyCompositeSamplers = null;

        if (staleFbo <= 0 && staleColorTex <= 0 && staleBloomTex <= 0 && staleDepthTex <= 0) return;
        // reload / logout can run on another thread, gl deletes have to happen on the render thread
        Runnable freeOverlayStuff = () -> {
            if (staleFbo > 0) GL33C.glDeleteFramebuffers(staleFbo);
            if(staleColorTex > 0) GL33C.glDeleteTextures(staleColorTex);
            if(staleBloomTex > 0) GL33C.glDeleteTextures(staleBloomTex);
            if (staleDepthTex > 0) GL33C.glDeleteTextures(staleDepthTex);
        };
        if (RenderSystem.isOnRenderThread()) {
            freeOverlayStuff.run();
        } else {
            RenderSystem.recordRenderCall(freeOverlayStuff::run);
        }
    }

    public static void onReload() {
        Fragment compositeToClose = skyCompositeFragment;
        skyCompositeFragment = null;
        if (compositeToClose != null) {
            if(RenderSystem.isOnRenderThread()) {
                compositeToClose.close();
            } else {
                RenderSystem.recordRenderCall(compositeToClose::close);
            }
        }
        skyCompositeSamplers = null;
        lastCompositeSkyTex = -1;
        lastCompositeBloomTex = -1;
        lastCompositeCosmosDepthTex = -1;
        lastCompositeMcDepthTex = -1;
        lastCompositeDhDepthTex = -1;
        clearCosmosSunState();
        destroySkyOverlayFbo();
        ShaderEntityQueue.clear();
    }

    @SubscribeEvent
    public static void onLoggingOut(ClientPlayerNetworkEvent.LoggingOut event) {
        onReload();
    }

    private static boolean ensureIrisApi(){
        // iris is only reached by reflection, so cosmos still loads without it
        if(apiChecked) return !apiBroken;
        apiChecked = true;
        try {
            Class<?> apiClass = Class.forName("net.irisshaders.iris.api.v0.IrisApi");
            Method getInstance = apiClass.getMethod("getInstance");
            irisApiInstance = getInstance.invoke(null);
            if(irisApiInstance == null) {
                apiBroken = true;
                return false;
            }
            isShaderPackInUseMethod = apiClass.getMethod("isShaderPackInUse");
            isRenderingShadowPassMethod = apiClass.getMethod("isRenderingShadowPass");
            return true;
        } catch(Throwable irisBreakage) {
            failApi(irisBreakage);
            return false;
        }
    }

    private static Matrix4f getIrisGbufferModelView() {
        if (!CosmosCompat.Oculus) return null;
        try {
            if (!capturedStateChecked) {
                capturedStateChecked = true;
                Class<?> irisStateClass = Class.forName("net.irisshaders.iris.uniforms.CapturedRenderingState");
                Field irisStateSingleton = irisStateClass.getField("INSTANCE");
                capturedStateInstance = irisStateSingleton.get(null);
                capturedStateGetGbufferMvMethod = irisStateClass.getMethod("getGbufferModelView");
            }
            if(capturedStateInstance == null || capturedStateGetGbufferMvMethod == null) return null;
            Object gbufferMvBoxed = capturedStateGetGbufferMvMethod.invoke(capturedStateInstance);
            return gbufferMvBoxed instanceof Matrix4f mat ? mat : null;
        } catch (Throwable ignored) {
            return null;
        }
    }

    private static void failApi(Throwable irisBreakage){
        apiBroken = true;
        if(!loggedApiFailure) {
            loggedApiFailure = true;
            CosmosMod.LOGGER.warn("[ShaderCompat] Oculus/Iris API unavailable, disabling shader bridge: {}", irisBreakage.toString());
        }
    }

    private static Object getActiveIrisPipeline(){
        if(!CosmosCompat.Oculus) return null;
        try {
            if (!pipelineChecked){
                pipelineChecked = true;
                Class<?> irisClass = Class.forName("net.irisshaders.iris.Iris");
                irisGetPipelineManagerMethod = irisClass.getMethod("getPipelineManager");
            }
            if (irisGetPipelineManagerMethod == null) return null;
            Object pipelineManager = irisGetPipelineManagerMethod.invoke(null);
            if (pipelineManager == null) return null;
            if (pipelineManagerGetPipelineMethod == null) {
                pipelineManagerGetPipelineMethod = pipelineManager.getClass().getMethod("getPipelineNullable");
            }
            return pipelineManagerGetPipelineMethod.invoke(pipelineManager);
        } catch(Throwable ignored) {
            return null;
        }
    }

    private static int queryIrisSceneDepthTexture() {
        Object pipeline = getActiveIrisPipeline();
        if (pipeline == null) return -1;
        try {
            ensurePipelineReflection(pipeline);
            if(pipelineRenderTargetsField == null) return -1;
            Object irisRenderTargets = pipelineRenderTargetsField.get(pipeline);
            if (irisRenderTargets == null) return -1;
            if (renderTargetsGetDepthMethod == null) {
                renderTargetsGetDepthMethod = irisRenderTargets.getClass().getMethod("getDepthTexture");
            }
            Object depthTexIdBoxed = renderTargetsGetDepthMethod.invoke(irisRenderTargets);
            return depthTexIdBoxed instanceof Number boxedNumber ? boxedNumber.intValue() : -1;
        } catch(Throwable ignored) {
            return -1;
        }
    }

    private static void ensurePipelineReflection(Object pipeline) {
        Class<?> pipelineClass = pipeline.getClass();
        // cached per pipeline class, handles from another class are useless so they all get dropped when it changes
        if(cachedPipelineClass == pipelineClass) return;
        cachedPipelineClass = pipelineClass;
        pipelineRenderTargetsField = findField(pipelineClass, "renderTargets");
        try {
            pipelineGetDhCompatMethod = pipelineClass.getMethod("getDHCompat");
        } catch(Throwable ignored) {
            pipelineGetDhCompatMethod = null;
        }
        renderTargetsGetDepthMethod = null;
        dhCompatGetDepthTexMethod = null;
        dhCompatGetInstanceMethod = null;
        dhInternalGetSolidFbMethod = null;
        dhInternalCopyTranslucentsMethod = null;
        glFramebufferGetIdMethod = null;
        glFramebufferHasDepthMethod = null;
    }

    // the field can sit on a superclass of the pipeline, so look up the hierarchy
    private static Field findField(Class<?> startClass, String fieldName) {
        for (Class<?> currentClass = startClass; currentClass != null && currentClass != Object.class; currentClass = currentClass.getSuperclass()){
            try {
                Field foundField = currentClass.getDeclaredField(fieldName);
                foundField.setAccessible(true);
                return foundField;
            } catch (NoSuchFieldException ignored) {
            }
        }
        return null;
    }
}
