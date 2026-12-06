package net.distant.cosmos.core.client.render.item.base;


import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.Sheets;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.registries.ForgeRegistries;

// draws the normal baked item model by hand. needed so the item can go trough a custom renderer but still look like its json model
public abstract class BakedModelItemRenderer extends BlockEntityWithoutLevelRenderer {

    protected BakedModelItemRenderer() {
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
        Minecraft client = Minecraft.getInstance();
        ResourceLocation itemId = ForgeRegistries.ITEMS.getKey(stack.getItem());
        // used for inventory
        BakedModel model = client.getModelManager().getModel(new ModelResourceLocation(itemId, "inventory"));
        poseStack.pushPose();
        model.getTransforms().getTransform(context).apply(false, poseStack);
        // model is centered on 0.5 so move it back, same order vanilla ItemRenderer uses (read through it to figure this out)
        poseStack.translate(-0.5, -0.5, -0.5);

        // translucent sheet, needed for the alpha
        RenderType itemRenderType = Sheets.translucentItemSheet();
        VertexConsumer foilBuf = ItemRenderer.getFoilBufferDirect(buf, itemRenderType, true, stack.hasFoil());
        client.getItemRenderer().renderModelLists(model, stack, light, overlay, poseStack, foilBuf);


        poseStack.popPose();
    }
}
