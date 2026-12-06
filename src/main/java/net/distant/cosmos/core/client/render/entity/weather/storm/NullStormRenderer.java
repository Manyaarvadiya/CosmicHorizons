package net.distant.cosmos.core.client.render.entity.weather.storm;

import com.mojang.blaze3d.vertex.PoseStack;
import net.distant.cosmos.core.entity.weather.storm.StormEntity;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;

// the storm is drawn somewhere else, this only gives the entity a renderer
public class NullStormRenderer extends EntityRenderer<StormEntity> {

    private static final ResourceLocation TEXTURE = new ResourceLocation("cosmos", "textures/entity/empty.png");

    public NullStormRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public void render(StormEntity entity, float yaw, float partialTick,
                       PoseStack pose, MultiBufferSource buffers, int light) {}

    @Override
    public ResourceLocation getTextureLocation(StormEntity entity) {
        return TEXTURE;
    }
}
