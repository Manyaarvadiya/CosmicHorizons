package net.distant.cosmos.mixins.client.suit.particle;

import com.mojang.blaze3d.vertex.PoseStack;
import net.distant.cosmos.core.suit.SpaceSuitGeometry;
import net.distant.cosmos.core.suit.SpaceSuitMovement;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.particle.ParticleEngine;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.world.entity.player.Player;
import org.joml.Quaternionf;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ParticleEngine.class)
public abstract class ParticleEngineMixin {
    @Inject(
            method = "render(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource$BufferSource;Lnet/minecraft/client/renderer/LightTexture;Lnet/minecraft/client/Camera;FLnet/minecraft/client/renderer/culling/Frustum;)V",
            at = @At("HEAD"),
            require = 0,
            remap = false
    )
    private void cosmos$alignBillboards(PoseStack poseStack, MultiBufferSource.BufferSource bufferSource, LightTexture lightTexture,
                                        Camera camera, float partialTick, Frustum frustum, CallbackInfo callbackInfo) {
        this.cosmos$alignCamera(camera, partialTick, true);
    }

    @Inject(
            method = "render(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource$BufferSource;Lnet/minecraft/client/renderer/LightTexture;Lnet/minecraft/client/Camera;FLnet/minecraft/client/renderer/culling/Frustum;)V",
            at = @At("RETURN"),
            require = 0,
            remap = false
    )
    private void cosmos$restoreBillboards(PoseStack poseStack, MultiBufferSource.BufferSource bufferSource, LightTexture lightTexture,
                                          Camera camera, float partialTick, Frustum frustum, CallbackInfo callbackInfo) {
        this.cosmos$alignCamera(camera, partialTick, false);
    }

    private void cosmos$alignCamera(Camera camera, float partialTick, boolean upright) {
        if (!(camera.getEntity() instanceof Player player) || !SpaceSuitMovement.isViewActive(player)) return;

        boolean mirrored = camera.isDetached() && Minecraft.getInstance().options.getCameraType().isMirrored();
        Quaternionf rotation = SpaceSuitGeometry.getBillboardRotation(player, partialTick, mirrored);

        camera.rotation().set(upright ? SpaceSuitGeometry.upright(rotation) : rotation);
    }

    @ModifyVariable(
            method = "render(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource$BufferSource;Lnet/minecraft/client/renderer/LightTexture;Lnet/minecraft/client/Camera;FLnet/minecraft/client/renderer/culling/Frustum;)V",
            at = @At("HEAD"),
            argsOnly = true,
            require = 0,
            remap = false
    )

    private Frustum cosmos$skipParticleCulling(Frustum frustum){
        LocalPlayer player = Minecraft.getInstance().player;
        return player != null && SpaceSuitMovement.isViewActive(player) ? null : frustum;
    }
}
