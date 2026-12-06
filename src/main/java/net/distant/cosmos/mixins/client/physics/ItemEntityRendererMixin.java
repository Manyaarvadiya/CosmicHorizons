package net.distant.cosmos.mixins.client.physics;

import com.mojang.blaze3d.vertex.PoseStack;
import net.distant.cosmos.core.client.render.entity.ItemTumble;
import net.distant.cosmos.core.client.render.entity.ThrownItemRenderer;
import net.distant.cosmos.core.item.ThrowableItem;
import net.distant.cosmos.core.suit.SpaceSuitMovement;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.world.item.ItemDisplayContext;
import org.joml.Vector3f;
import net.minecraft.client.renderer.entity.ItemEntityRenderer;
import net.minecraft.world.entity.item.ItemEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ItemEntityRenderer.class)
public abstract class ItemEntityRendererMixin {

    @Inject(
            method = "render(Lnet/minecraft/world/entity/item/ItemEntity;FFLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;I)V",
            at = @At("HEAD"),
            cancellable = true
    )
    private void cosmos$renderThrownItem(ItemEntity thrownItem, float yaw, float partialTick,
                                         PoseStack poseStack, MultiBufferSource buffers, int light, CallbackInfo callbackInfo) {
        if (ThrownItemRenderer.render(thrownItem, partialTick)) callbackInfo.cancel();
    }

    private static final String RENDER = "render(Lnet/minecraft/world/entity/item/ItemEntity;FFLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;I)V";

    // ours handle their own rotation so they are skipped
    @Unique
    private static boolean cosmos$tumbles(ItemEntity thrownItem) {
        if (thrownItem.getItem().getItem() instanceof ThrowableItem) return false;
        return SpaceSuitMovement.isInSpace(thrownItem.level());
    }

    // hooked in front of the vanilla spin, the pivot is the ground display translation of the model
    // (block items sit about 3/16 above that point, flat ones 2/16)
    @Inject(
            method = RENDER,
            at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/vertex/PoseStack;mulPose(Lorg/joml/Quaternionf;)V", ordinal = 0)
    )
    private void cosmos$tumble(ItemEntity thrownItem, float yaw, float partialTick,
                               PoseStack poseStack, MultiBufferSource buffers, int light, CallbackInfo callbackInfo) {
        if(!cosmos$tumbles(thrownItem)) return;
        BakedModel model = Minecraft.getInstance().getItemRenderer().getModel(thrownItem.getItem(), thrownItem.level(), null, thrownItem.getId());
        Vector3f groundTranslation = model.getTransforms().getTransform(ItemDisplayContext.GROUND).translation;
        ItemTumble.apply(thrownItem, partialTick, poseStack, groundTranslation);
    }

    // no flat spin on top of the tumble
    @Redirect(
            method = RENDER,
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/item/ItemEntity;getSpin(F)F")
    )
    private float cosmos$noSpin(ItemEntity thrownItem, float partialTick) {
        return cosmos$tumbles(thrownItem) ? 0.0F : thrownItem.getSpin(partialTick);
    }
}
