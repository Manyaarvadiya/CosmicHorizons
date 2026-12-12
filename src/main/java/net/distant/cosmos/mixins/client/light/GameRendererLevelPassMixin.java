package net.distant.cosmos.mixins.client.light;

import com.mojang.blaze3d.vertex.PoseStack;
import net.distant.cosmos.core.client.render.universe.compat.ShaderCompat;
import net.distant.cosmos.core.client.render.universe.light.runtime.SpaceSunLight;
import net.minecraft.client.Camera;
import net.minecraft.client.renderer.GameRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(GameRenderer.class)
public abstract class GameRendererLevelPassMixin {

    // wraps renderLevel so the light runtime knows were inside the world pass.
    // star direction is resolved here too, it has to be ready before oculus builds shadows or runs the sky
    @Inject(method = "renderLevel", at = @At("HEAD"))
    private void cosmos$beginLevelPass(float partialTicks, long finishTimeNano, PoseStack poseStack, CallbackInfo callbackInfo) {
        ShaderCompat.setRenderingHand(false);
        ShaderCompat.updateCosmosSunState(partialTicks);
        SpaceSunLight.beginLevelPass();
    }

    @Inject(method = "renderLevel", at = @At("RETURN"))
    private void cosmos$endLevelPass(float partialTicks, long finishTimeNano, PoseStack poseStack, CallbackInfo callbackInfo) {
        ShaderCompat.setRenderingHand(false);
        SpaceSunLight.endLevelPass();
    }

    @Inject(method = "renderItemInHand", at = @At("HEAD"))
    private void cosmos$beginHandPass(PoseStack poseStack, Camera camera, float partialTicks, CallbackInfo callbackInfo) {
        ShaderCompat.setRenderingHand(true);
    }

    @Inject(method = "renderItemInHand", at = @At("RETURN"))
    private void cosmos$endHandPass(PoseStack poseStack, Camera camera, float partialTicks, CallbackInfo callbackInfo) {
        ShaderCompat.setRenderingHand(false);
    }
}
