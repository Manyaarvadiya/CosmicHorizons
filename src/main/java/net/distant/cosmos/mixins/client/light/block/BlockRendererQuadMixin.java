package net.distant.cosmos.mixins.client.light.block;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.distant.cosmos.core.client.render.universe.light.runtime.SunLighting;
import net.minecraft.client.renderer.block.ModelBlockRenderer;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(ModelBlockRenderer.class)
public abstract class BlockRendererQuadMixin {

    private static final String PUT_QUAD_DATA =
            "Lnet/minecraft/client/renderer/block/ModelBlockRenderer;putQuadData(Lnet/minecraft/world/level/BlockAndTintGetter;Lnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/core/BlockPos;Lcom/mojang/blaze3d/vertex/VertexConsumer;Lcom/mojang/blaze3d/vertex/PoseStack$Pose;Lnet/minecraft/client/renderer/block/model/BakedQuad;FFFFIIIII)V";

    @Shadow
    protected abstract void putQuadData(BlockAndTintGetter level, BlockState state, BlockPos position,
                                        VertexConsumer consumer, PoseStack.Pose poseEntry, BakedQuad bakedQuad,
                                        float cornerBrightness0, float cornerBrightness1, float cornerBrightness2, float cornerBrightness3,
                                        int cornerLight0, int cornerLight1, int cornerLight2, int cornerLight3, int overlay);

    // read through vanillas ModelBlockRenderer to find where putQuadData gets called
    // cornerBrightness0..3 = ao brightness per corner, cornerLight0..3 = packed light per corner
    @Redirect(method = {"renderModelFaceAO", "renderModelFaceFlat"}, at = @At(value = "INVOKE", target = PUT_QUAD_DATA))
    private void cosmos$putSunLitQuad(ModelBlockRenderer blockRenderer, BlockAndTintGetter blockReaderLevel, BlockState blockState, BlockPos position,
                                      VertexConsumer consumer, PoseStack.Pose poseEntry, BakedQuad bakedQuad,
                                      float cornerBrightness0, float cornerBrightness1, float cornerBrightness2, float cornerBrightness3,
                                      int cornerLight0, int cornerLight1, int cornerLight2, int cornerLight3, int overlay){
        if (SunLighting.isActive()) {
            int[] shadedCornerLights = SunLighting.shadeQuad(blockReaderLevel, position, bakedQuad.getDirection(), bakedQuad.getVertices(), cornerLight0, cornerLight1, cornerLight2, cornerLight3);

            if(shadedCornerLights != null) {
                cornerLight0 = shadedCornerLights[0];
                cornerLight1 = shadedCornerLights[1];
                cornerLight2 = shadedCornerLights[2];
                cornerLight3 = shadedCornerLights[3];
                // if the 0-2 diagonal ends up brighter than the 1-3 one rotate the quad one vertex,
                // same ao flip vanilla does, it stops the quad from splitting along the darker diagonal
                if (cosmos$brightness(cornerBrightness0, cornerLight0) + cosmos$brightness(cornerBrightness2, cornerLight2) > cosmos$brightness(cornerBrightness1, cornerLight1) + cosmos$brightness(cornerBrightness3, cornerLight3)) {
                    bakedQuad = cosmos$rotate(bakedQuad);

                    float heldBrightness = cornerBrightness0;
                    cornerBrightness0 = cornerBrightness1;
                    cornerBrightness1 = cornerBrightness2;
                    cornerBrightness2 = cornerBrightness3;
                    cornerBrightness3 = heldBrightness;
                    int heldLight = cornerLight0;

                    cornerLight0 = cornerLight1;
                    cornerLight1 = cornerLight2;
                    cornerLight2 = cornerLight3;
                    cornerLight3 = heldLight;
                }
            }
        }

        this.putQuadData(blockReaderLevel, blockState, position, consumer, poseEntry, bakedQuad, cornerBrightness0, cornerBrightness1, cornerBrightness2, cornerBrightness3, cornerLight0, cornerLight1, cornerLight2, cornerLight3, overlay);
    }

    // light >> 16 & 0xFF is the sky half, light & 0xFF the block half, just added together
    private static float cosmos$brightness(float shadeFactor, int packedLight) {
        return shadeFactor*(((packedLight >> 16) & 0xFF) + (packedLight & 0xFF));
    }

    // shifts the 4 vertices by one so the corners line up with the rotated brightness / light values
    private static BakedQuad cosmos$rotate(BakedQuad bakedQuad){
        int[] sourceVertices = bakedQuad.getVertices();
        int vertexStride = sourceVertices.length / 4;
        int[] rotated = new int[sourceVertices.length];

        for (int i = 0; i < 4; i++) {
            System.arraycopy(sourceVertices, ((i + 1) & 3) * vertexStride, rotated, i * vertexStride, vertexStride);
        }
        return new BakedQuad(rotated, bakedQuad.getTintIndex(), bakedQuad.getDirection(), bakedQuad.getSprite(), bakedQuad.isShade());
    }
}