package net.distant.cosmos.mixins.client.sky;

import com.mojang.blaze3d.systems.RenderSystem;
import net.distant.cosmos.core.client.render.universe.compat.DistantHorizonsCompat;
import net.distant.cosmos.core.client.render.universe.compat.ShaderCompat;
import net.distant.cosmos.core.client.render.universe.sky.SkySettings;
import net.minecraft.client.Camera;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.FogRenderer;
import net.minecraft.world.level.material.FogType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(FogRenderer.class)
public abstract class FogRendererMixin {

    @Shadow private static float fogRed;
    @Shadow private static float fogGreen;
    @Shadow private static float fogBlue;

    @Inject(
            method = "setupColor(Lnet/minecraft/client/Camera;FLnet/minecraft/client/multiplayer/ClientLevel;IF)V",
            at = @At("TAIL")
    )
    private static void cosmos$blackBackground(Camera camera, float partialTick, ClientLevel level,
                                               int renderDistance, float darkenWorld, CallbackInfo callbackInfo) {
        boolean submerged = camera.getFluidInCamera() != FogType.NONE;
        boolean inSpace = DistantHorizonsCompat.isInSpaceDimension();
        boolean shadersActive = ShaderCompat.isShaderPackInUse();
        boolean suppressDhFog = !shadersActive && SkySettings.skybox() && SkySettings.atmosphere() && !submerged && !inSpace;
        boolean suppressDhClouds = inSpace || (SkySettings.skybox() && (!shadersActive || !SkySettings.atmosphere()));
        DistantHorizonsCompat.syncDhFog(suppressDhFog);
        DistantHorizonsCompat.syncDhClouds(suppressDhClouds);

        if(!SkySettings.skybox() || submerged) return;

        if(shadersActive) {
            // keep native fog color on atmospheric planets for shaderpacks; darken airless moons and space
            if(SkySettings.atmosphere()) return;
            fogRed = 0f;
            fogGreen = 0f;
            fogBlue = 0f;
            RenderSystem.clearColor(0f, 0f, 0f, 1f);
            return;
        }

        if (!SkySettings.atmosphere()) {
            RenderSystem.clearColor(0f, 0f, 0f, 1f);
            return;
        }

        fogRed = 0f;
        fogGreen = 0f;
        fogBlue = 0f;
        RenderSystem.clearColor(0f, 0f, 0f, 1f);
    }

    @Inject(
            method = "setupFog(Lnet/minecraft/client/Camera;Lnet/minecraft/client/renderer/FogRenderer$FogMode;FZF)V",
            at = @At("TAIL")
    )
    private static void cosmos$noFog(Camera camera, FogRenderer.FogMode mode, float farPlane,
                                     boolean thickFog, float partialTick, CallbackInfo callbackInfo) {
        if (ShaderCompat.isShaderPackInUse()) return;
        if (!SkySettings.skybox() || !SkySettings.atmosphere()) return;
        if (camera.getFluidInCamera() != FogType.NONE) return;
        RenderSystem.setShaderFogStart(1.0E7f);
        RenderSystem.setShaderFogEnd(2.0E7f);
    }
}