package net.distant.cosmos.core.client.render.universe.compat;

import com.seibel.distanthorizons.api.DhApi;
import com.seibel.distanthorizons.api.interfaces.config.IDhApiConfigValue;
import com.seibel.distanthorizons.api.methods.events.sharedParameterObjects.DhApiRenderParam;
import com.seibel.distanthorizons.api.objects.DhApiResult;
import net.distant.cosmos.CosmosMod;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import org.joml.Matrix4f;

@OnlyIn(Dist.CLIENT)
final class DistantHorizonsApi {

    // dh older than the api jar we built against throws LinkageError, after the first one we stop asking
    private static boolean broken;
    private static boolean loggedFogFailure;
    private static boolean loggedCloudFailure;
    private static boolean loggedRenderParamFailure;

    private DistantHorizonsApi() {
    }

    static boolean isBroken() {
        return broken;
    }

    // delayed is null until dh finished loading
    private static boolean ready() {
        return !broken && DhApi.Delayed.configs != null;
    }

    static float configuredLodDistanceBlocks() {
        if (!ready()) return 0f;
        try {
            var graphics = DhApi.Delayed.configs.graphics();
            if (Boolean.FALSE.equals(graphics.renderingEnabled().getValue())) return 0f;
            // dh gives the radius in chunks, the fog code wants blocks
            Integer chunkRadius = graphics.chunkRenderDistance().getValue();
            return chunkRadius == null ? 0f : chunkRadius * 16f;
        } catch (LinkageError apiMismatch) {
            markBroken(apiMismatch);
            return 0f;
        } catch (RuntimeException ignored) {
            return 0f;
        }
    }

    static boolean setFogSuppressed(boolean suppress) {
        if (!ready()) return false;
        try {
            override(DhApi.Delayed.configs.graphics().fog().enableDhFog(), suppress);
            return true;
        } catch (LinkageError apiMismatch) {
            markBroken(apiMismatch);
        } catch (RuntimeException dhFailure) {
            if (!loggedFogFailure) {
                loggedFogFailure = true;
                CosmosMod.LOGGER.warn("[DistantHorizonsCompat] Failed to sync DH fog override: {}", dhFailure.toString());
            }
        }
        return false;
    }

    static boolean setCloudsSuppressed(boolean suppress) {
        if (!ready()) return false;
        try {
            override(DhApi.Delayed.configs.graphics().genericRendering().cloudRenderingEnabled(), suppress);
            return true;
        } catch (LinkageError apiMismatch) {
            markBroken(apiMismatch);
        } catch (RuntimeException dhFailure) {
            if (!loggedCloudFailure) {
                loggedCloudFailure = true;
                CosmosMod.LOGGER.warn("[DistantHorizonsCompat] Failed to sync DH cloud override: {}", dhFailure.toString());
            }
        }
        return false;
    }

    // setValue(value, name) is api 7.2+, the plain one works on every version
    private static void override(IDhApiConfigValue<Boolean> option, boolean suppress) {
        // if (suppress) setValueWithSource.invoke(option, Boolean.FALSE, "Cosmic Horizons");  // needed api 7.2
        if (suppress) option.setValue(Boolean.FALSE);
        else option.clearValue();
    }

    static int depthTextureId() {
        if (broken || DhApi.Delayed.renderProxy == null) return -1;
        try {
            // a failed result or one without a payload both mean there is no depth texture to use
            DhApiResult<Integer> depthTexture = DhApi.Delayed.renderProxy.getDhDepthTextureId();
            return depthTexture != null && depthTexture.success && depthTexture.payload != null ? depthTexture.payload : -1;
        } catch (LinkageError apiMismatch) {
            markBroken(apiMismatch);
            return -1;
        } catch (RuntimeException ignored) {
            return -1;
        }
    }

    static boolean readRenderParam(Object renderParam, Matrix4f proj, Matrix4f view, float[] clip) {
        if (broken || !(renderParam instanceof DhApiRenderParam param)) return false;
        try {
            if (param.dhProjectionMatrix == null || param.dhModelViewMatrix == null) return false;
            // float[] projVals = (float[]) matGetValuesMethod.invoke(dhProjObj);
            float[] projVals = param.dhProjectionMatrix.getValuesAsArray();
            float[] viewVals = param.dhModelViewMatrix.getValuesAsArray();
            if (projVals == null || projVals.length < 16 || viewVals == null || viewVals.length < 16) return false;

            // row major from dh while joml needs column one ig
            proj.set(projVals).transpose();
            view.set(viewVals).transpose();
            // near / far go with the matrices, DistantHorizonsCompat needs them to tell reverse z
            clip[0] = param.nearClipPlane;
            clip[1] = param.farClipPlane;
            return true;
        } catch (LinkageError apiMismatch) {
            markBroken(apiMismatch);
            return false;
        } catch (RuntimeException dhFailure) {
            if (!loggedRenderParamFailure) {
                loggedRenderParamFailure = true;
                CosmosMod.LOGGER.warn("[DistantHorizonsCompat] Failed to capture DH LOD render state: {}", dhFailure.toString());
            }
            return false;
        }
    }

    private static void markBroken(LinkageError apiMismatch) {
        if (!broken) {
            CosmosMod.LOGGER.warn("[DistantHorizonsCompat] DH api does not match what Cosmos was built against, DH compat is off: {}", apiMismatch.toString());
        }
        broken = true;
    }
}
