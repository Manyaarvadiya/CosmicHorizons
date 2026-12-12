package net.distant.cosmos.mixins.client.compat;

import com.mojang.blaze3d.vertex.PoseStack;
import net.distant.cosmos.core.client.render.universe.compat.ShaderCompat;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(targets = "net.irisshaders.iris.shadows.ShadowMatrices", remap = false)
public abstract class OculusShadowMatricesMixin {

    @Inject(
            method = "createBaselineModelViewMatrix(Lcom/mojang/blaze3d/vertex/PoseStack;FF)V",
            at = @At("HEAD"),
            cancellable = true,
            remap = false,
            require = 0
    )
    private static void cosmos$overrideShadowBaselineMatrix(PoseStack shadowPoseStack, float shadowAngle,
                                                            float sunPathRotation, CallbackInfo ci) {
        // iris builds the shadow view from the vanilla shadow angle, this points it at the cosmos light instead
        if (ShaderCompat.applyShadowBaselineModelViewMatrix(shadowPoseStack)) {
            ci.cancel();
        }
    }
}
