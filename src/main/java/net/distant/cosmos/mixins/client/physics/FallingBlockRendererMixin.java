package net.distant.cosmos.mixins.client.physics;

import com.mojang.blaze3d.vertex.PoseStack;
import net.distant.cosmos.core.client.render.entity.blackhole.SpaghettiStretch;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.FallingBlockRenderer;
import net.minecraft.world.entity.item.FallingBlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(FallingBlockRenderer.class)
public abstract class FallingBlockRendererMixin {

    private static final String RENDER = "render(Lnet/minecraft/world/entity/item/FallingBlockEntity;FFLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;I)V";

    @Unique
    private boolean cosmos$stretched;

    @Inject(method = RENDER, at = @At("HEAD"))
    private void cosmos$stretch(FallingBlockEntity fallingBlock, float entityYaw, float partialTick, PoseStack poseStack,
                                MultiBufferSource bufferSource, int packedLight, CallbackInfo callbackInfo) {
        cosmos$stretched = SpaghettiStretch.apply(fallingBlock, poseStack, partialTick);
    }

    @Inject(method = RENDER, at = @At("RETURN"))
    private void cosmos$restore(FallingBlockEntity fallingBlock, float entityYaw, float partialTick, PoseStack poseStack,
                                MultiBufferSource bufferSource, int packedLight, CallbackInfo callbackInfo) {
        if (!cosmos$stretched) return;

        cosmos$stretched = false;
        SpaghettiStretch.restore(poseStack);
    }
}