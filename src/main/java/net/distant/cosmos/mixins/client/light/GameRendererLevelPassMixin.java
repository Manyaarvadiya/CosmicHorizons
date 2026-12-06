package net.distant.cosmos.mixins.client.light;

import com.mojang.blaze3d.vertex.PoseStack;
import net.distant.cosmos.core.client.render.universe.light.runtime.SpaceSunLight;
import net.minecraft.client.renderer.GameRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(GameRenderer.class)
public abstract class GameRendererLevelPassMixin {

    // brackets the whole renderLevel call so the light runtime knows when were inside the world pass
    @Inject(method = "renderLevel", at = @At("HEAD"))
    private void cosmos$beginLevelPass(float partialTicks, long finishTimeNano, PoseStack poseStack, CallbackInfo callbackInfo) {
        SpaceSunLight.beginLevelPass();
    }

    @Inject(method = "renderLevel", at = @At("RETURN"))
    private void cosmos$endLevelPass(float partialTicks, long finishTimeNano, PoseStack poseStack, CallbackInfo callbackInfo) {
        SpaceSunLight.endLevelPass();
    }
}
