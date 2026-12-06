package net.distant.cosmos.core.client.render.entity.weather.meteor;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.distant.cosmos.core.entity.weather.meteor.MeteorShardEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

@OnlyIn(Dist.CLIENT)
// just a spinning magma block
public class MeteorShardRenderer extends EntityRenderer<MeteorShardEntity> {

    private static final float SCALE = 0.4f;
    private static final BlockState MAGMA = Blocks.MAGMA_BLOCK.defaultBlockState();
    private static final ResourceLocation TEXTURE = new ResourceLocation("minecraft", "textures/block/magma.png");

    public MeteorShardRenderer(EntityRendererProvider.Context context) {
        super(context);
        shadowRadius = 0f;
    }

    @Override
    public void render(MeteorShardEntity shardEntity, float yaw, float partialTick,
                       PoseStack pose, MultiBufferSource buffers, int light) {
        float age = shardEntity.tickCount + partialTick;
        float spin = 1.0f + (shardEntity.getId() % 7) * 0.15f;

        pose.pushPose();
        pose.translate(0.0f, SCALE / 2, 0.0f);
        pose.mulPose(Axis.XP.rotationDegrees(age * 4.7f*spin));
        pose.mulPose(Axis.YP.rotationDegrees(age * 3.1f * spin));
        pose.scale(SCALE, SCALE, SCALE);
        pose.translate(-0.5f, -0.5f, -0.5f);
        Minecraft.getInstance().getBlockRenderer()
                .renderSingleBlock(MAGMA, pose, buffers, LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY);
        pose.popPose();
    }

    @Override
    public ResourceLocation getTextureLocation(MeteorShardEntity shardEntity) {
        return TEXTURE;
    }
}
