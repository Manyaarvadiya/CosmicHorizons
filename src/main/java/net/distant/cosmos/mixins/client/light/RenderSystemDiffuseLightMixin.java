package net.distant.cosmos.mixins.client.light;

import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import net.distant.cosmos.core.client.render.universe.compat.ShaderCompat;
import net.distant.cosmos.core.client.render.universe.light.runtime.SunLighting;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(RenderSystem.class)
public abstract class RenderSystemDiffuseLightMixin {

    @Inject(
            method = "setupLevelDiffuseLighting(Lorg/joml/Vector3f;Lorg/joml/Vector3f;Lorg/joml/Matrix4f;)V",
            at = @At("HEAD"),
            cancellable = true,
            remap = false
    )
    private static void cosmos$sunDiffuseLighting(Vector3f vanillaDiffuseDirection0, Vector3f vanillaDiffuseDirection1, Matrix4f viewMatrix, CallbackInfo callbackInfo) {
        if (ShaderCompat.isShaderPackInUse() || ShaderCompat.isRenderingHand()) return;
        if(SunLighting.isActive() && SunLighting.isRenderingLevel()) {
            Vector3f sunDirectionWorld = SunLighting.sun().direction();

            // vanilla gets the sun dir for both diffuse lights, then we cancel its own setup, its default light dirs are useless for us
            GlStateManager.setupLevelDiffuseLighting(sunDirectionWorld, sunDirectionWorld, viewMatrix);
            SunLighting.bindView(viewMatrix);
            callbackInfo.cancel();
        }
    }
}
