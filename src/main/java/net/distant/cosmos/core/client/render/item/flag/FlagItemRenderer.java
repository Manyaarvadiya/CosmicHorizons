package net.distant.cosmos.core.client.render.item.flag;

import com.mojang.blaze3d.vertex.PoseStack;
import net.distant.cosmos.core.block.FlagBlock;
import net.distant.cosmos.core.client.render.block.FlagRenderer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BannerBlockEntity;

// flag item: white unless the stack carries a banner (FlagBlock.cloneFor writes it on middle click). same cloth code as the placed one
public class FlagItemRenderer extends BlockEntityWithoutLevelRenderer {

    public FlagItemRenderer() {
        super(Minecraft.getInstance().getBlockEntityRenderDispatcher(), Minecraft.getInstance().getEntityModels());
    }

    @Override
    public void renderByItem(ItemStack stack, ItemDisplayContext context, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        DyeColor color = DyeColor.WHITE;
        ListTag patterns = null;
        CompoundTag banner = stack.getTagElement(FlagBlock.BANNER_TAG);
        if (banner != null) {
            color = DyeColor.byId(banner.getInt("Color"));
            if (banner.contains("Patterns", Tag.TAG_LIST)) patterns = banner.getList("Patterns", Tag.TAG_COMPOUND);
        }

        FlagRenderer.renderItem(pose, buffers, light, overlay, BannerBlockEntity.createPatterns(color, patterns));
    }
}
