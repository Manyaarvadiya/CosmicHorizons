package net.distant.cosmos.mixins.client.sky;

import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexBuffer;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.distant.cosmos.core.client.render.universe.compat.ShaderCompat;
import net.distant.cosmos.core.client.render.universe.sky.SkySettings;
import net.distant.cosmos.core.client.render.universe.sky.vanilla.VanillaSky;
import net.minecraft.client.Camera;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.ShaderInstance;
import org.joml.Matrix4f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LevelRenderer.class)
public abstract class LevelRendererMixin {

    private static final String RENDER_SKY = "renderSky(Lcom/mojang/blaze3d/vertex/PoseStack;Lorg/joml/Matrix4f;FLnet/minecraft/client/Camera;ZLjava/lang/Runnable;)V";

    @Shadow private VertexBuffer starBuffer;
    @Shadow private VertexBuffer skyBuffer;
    @Shadow private VertexBuffer darkBuffer;

    @Inject(method = RENDER_SKY, at = @At("HEAD"), cancellable = true)
    private void cosmos$noSky(PoseStack poseStack, Matrix4f proj, float partialTick,
                              Camera cam, boolean isFoggy, Runnable skyFogSetup, CallbackInfo callbackInfo) {
        if (VanillaSky.isReplaying() || !SkySettings.skybox()) return;
        if (ShaderCompat.isShaderPackInUse()) {
            if (SkySettings.atmosphere()) return;
            callbackInfo.cancel();
            return;
        }
        if (!SkySettings.atmosphere()) VanillaSky.capture(poseStack, proj, partialTick, cam, isFoggy, skyFogSetup);
        callbackInfo.cancel();
    }

    @Redirect(
            method = RENDER_SKY,
            at = @At(
                    value = "INVOKE",
                    target = "Lcom/mojang/blaze3d/vertex/BufferUploader;drawWithShader(Lcom/mojang/blaze3d/vertex/BufferBuilder$RenderedBuffer;)V"
            )
    )
    private void cosmos$noCelestials(BufferBuilder.RenderedBuffer buf) {
        if (!VanillaSky.isReplaying()) {
            BufferUploader.drawWithShader(buf);
            return;
        }

        if (buf.drawState().mode() != VertexFormat.Mode.TRIANGLE_FAN) {
            buf.release();
            return;
        }

        RenderSystem.blendFunc(GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE);
        BufferUploader.drawWithShader(buf);
        RenderSystem.blendFunc(GlStateManager.SourceFactor.ONE, GlStateManager.DestFactor.ONE);
    }

    @Redirect(
            method = RENDER_SKY,
            at = @At(
                    value = "INVOKE",
                    target = "Lcom/mojang/blaze3d/vertex/VertexBuffer;drawWithShader(Lorg/joml/Matrix4f;Lorg/joml/Matrix4f;Lnet/minecraft/client/renderer/ShaderInstance;)V"
            )
    )
    private void cosmos$noStars(VertexBuffer buf, Matrix4f modelView, Matrix4f projection, ShaderInstance shader) {
        if(!VanillaSky.isReplaying()) {
            buf.drawWithShader(modelView, projection, shader);
            return;
        }

        if (buf == starBuffer || buf == darkBuffer) return;
        if (buf != skyBuffer) {
            buf.drawWithShader(modelView, projection, shader);
            return;
        }

        buf.drawWithShader(modelView, projection, shader);

        float[] color = RenderSystem.getShaderColor();
        float[] fog = RenderSystem.getShaderFogColor();
        RenderSystem.setShaderColor(fog[0], fog[1], fog[2], 1f);

        darkBuffer.bind();
        darkBuffer.drawWithShader(modelView, projection, shader);
        RenderSystem.disableCull();
        VertexBuffer skirt = VanillaSky.skirt();
        skirt.bind();
        skirt.drawWithShader(modelView, projection, shader);
        VertexBuffer.unbind();
        RenderSystem.enableCull();

        RenderSystem.setShaderColor(color[0], color[1], color[2], color[3]);
    }
}