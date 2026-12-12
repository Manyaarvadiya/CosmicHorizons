package net.distant.cosmos.mixins.client.compat;

import net.distant.cosmos.core.client.render.universe.compat.ShaderCompat;
import org.joml.Vector4f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Pseudo
@Mixin(targets = "net.irisshaders.iris.uniforms.CelestialUniforms", remap = false)
public abstract class OculusCelestialUniformsMixin {

    @Inject(method = "getCelestialPosition(F)Lorg/joml/Vector4f;", at = @At("HEAD"), cancellable = true, remap = false, require = 0)
    private void cosmos$overrideCelestialPosition(float celestialDistance, CallbackInfoReturnable<Vector4f> cir) {
        // the pack asks iris where the sun is, answer with the cosmos star
        if (!ShaderCompat.isCosmosSunActive()) return;
        Vector4f cosmosPosition = ShaderCompat.computeCelestialPosition(celestialDistance);
        if(cosmosPosition != null) {
            cir.setReturnValue(cosmosPosition);
        }
    }

    @Inject(method = "getCelestialPositionInWorldSpace(F)Lorg/joml/Vector4f;", at = @At("HEAD"), cancellable = true, remap = false, require = 0)
    private void cosmos$overrideCelestialPositionWorldSpace(float celestialDistance, CallbackInfoReturnable<Vector4f> cir) {
        if (!ShaderCompat.isCosmosSunActive()) return;
        Vector4f cosmosWorldPosition = ShaderCompat.computeCelestialPositionInWorldSpace(celestialDistance);
        if (cosmosWorldPosition != null) {
            cir.setReturnValue(cosmosWorldPosition);
        }
    }

    @Inject(method = "getSunAngle()F", at = @At("HEAD"), cancellable = true, remap = false, require = 0)
    private static void cosmos$overrideSunAngle(CallbackInfoReturnable<Float> cir) {
        // same for the angles packs use for day / night and for shadows
        if (ShaderCompat.isCosmosSunActive()) {
            cir.setReturnValue(ShaderCompat.getCosmosSunAngle());
        }
    }

    @Inject(method = "getShadowAngle()F", at = @At("HEAD"), cancellable = true, remap = false, require = 0)
    private static void cosmos$overrideShadowAngle(CallbackInfoReturnable<Float> cir) {
        if (ShaderCompat.isCosmosSunActive()) {
            cir.setReturnValue(ShaderCompat.getCosmosShadowAngle());
        }
    }

    @Inject(method = "isDay()Z", at = @At("HEAD"), cancellable = true, remap = false, require = 0)
    private static void cosmos$overrideIsDay(CallbackInfoReturnable<Boolean> cir) {
        if(ShaderCompat.isCosmosSunActive()){
            cir.setReturnValue(ShaderCompat.isCosmosDay());
        }
    }
}
