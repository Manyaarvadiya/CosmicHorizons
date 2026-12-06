package net.distant.cosmos.core.client.render.item.steelball;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.distant.cosmos.api.universe.Cosmos;
import net.distant.cosmos.core.item.steelball.SteelBallItem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;

// BlockEntityWithoutLevelRenderer is how forge lets an item draw custom stuff
public class SteelBallItemRenderer extends BlockEntityWithoutLevelRenderer {

    //private final ResourceLocation LOC =
    public SteelBallItemRenderer(){
        super(Minecraft.getInstance().getBlockEntityRenderDispatcher(),
                Minecraft.getInstance().getEntityModels());
    }

    @Override
    public void renderByItem(ItemStack stack,
                             ItemDisplayContext context,
                             PoseStack poseStack,
                             MultiBufferSource buf,
                             int light,
                             int overlay){
        if (!(stack.getItem() instanceof SteelBallItem ball)) return;

        // one texture per ball type
        ResourceLocation ballTexture = new ResourceLocation(Cosmos.MODID,
                "textures/item/steel_ball_" + ball.getBallType().id + ".png");

        poseStack.pushPose();
        // the cube is centered on 0 so it gets moved to the middle of the item
        poseStack.translate(0.5,0.5, 0.5);

        VertexConsumer vertexBuf = buf.getBuffer(RenderType.entitySolid(ballTexture));
        CubeMesh.render(poseStack,vertexBuf, light, overlay);
        poseStack.popPose();
    }
}
