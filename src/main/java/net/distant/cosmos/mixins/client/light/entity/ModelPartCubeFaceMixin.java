package net.distant.cosmos.mixins.client.light.entity;

import com.mojang.blaze3d.vertex.VertexConsumer;
import net.distant.cosmos.api.universe.light.shading.ModelFaceShader;
import net.distant.cosmos.core.client.render.universe.compat.ShaderCompat;
import net.distant.cosmos.core.client.render.universe.light.runtime.SunLighting;
import net.minecraft.client.model.geom.ModelPart;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(ModelPart.Cube.class)
public abstract class ModelPartCubeFaceMixin {

    // redirects the vertex call in compile so each vertex goes trough the shader first
    @Redirect(
            method = "compile",
            at = @At(
                    value = "INVOKE",
                    target = "Lcom/mojang/blaze3d/vertex/VertexConsumer;vertex(FFFFFFFFFIIFFF)V"
            )
    )
    private void cosmos$shadeModelFace(VertexConsumer consumer,
                                       float vertexX, float vertexY, float vertexZ,
                                       float red, float green, float blue, float alpha,
                                       float textureU, float textureV,
                                       int overlay, int packedLight,
                                       float faceNormalX, float faceNormalY, float faceNormalZ) {
        if (!ShaderCompat.isShaderPackInUse() && !ShaderCompat.isRenderingHand()
                && SunLighting.isRenderingLevel() && SunLighting.isActive()) {
            ModelFaceShader modelFaceShader = SunLighting.modelShader();

            modelFaceShader.shade(faceNormalX, faceNormalY, faceNormalZ, packedLight);
            packedLight = modelFaceShader.light(vertexX, vertexY, vertexZ);
            faceNormalX = modelFaceShader.normal().x;
            faceNormalY = modelFaceShader.normal().y;
            faceNormalZ = modelFaceShader.normal().z;
        }

        consumer.vertex(vertexX, vertexY, vertexZ, red, green, blue, alpha, textureU, textureV, overlay, packedLight, faceNormalX, faceNormalY, faceNormalZ);
    }
}
