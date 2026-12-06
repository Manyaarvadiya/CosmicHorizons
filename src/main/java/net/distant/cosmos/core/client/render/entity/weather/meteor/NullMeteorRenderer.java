package net.distant.cosmos.core.client.render.entity.weather.meteor;

import com.mojang.blaze3d.vertex.PoseStack;
import net.distant.cosmos.core.entity.weather.meteor.FallingMeteorEntity;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;

// im petty again - same as the storm one
public class NullMeteorRenderer extends EntityRenderer<FallingMeteorEntity> {

    private static final ResourceLocation TEXTURE = new ResourceLocation("cosmos", "textures/entity/empty.png");

    public NullMeteorRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public void render(FallingMeteorEntity meteorEntity, float yaw, float partialTick,
                       PoseStack pose, MultiBufferSource buffers, int light) {}

    @Override
    public ResourceLocation getTextureLocation(FallingMeteorEntity meteorEntity) {
        return TEXTURE;
    }
}
