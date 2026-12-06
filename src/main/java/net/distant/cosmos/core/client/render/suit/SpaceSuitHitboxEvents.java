package net.distant.cosmos.core.client.render.suit;

import com.mojang.blaze3d.vertex.PoseStack;
import net.distant.cosmos.CosmosMod;
import net.distant.cosmos.core.suit.SpaceSuitGeometry;
import net.distant.cosmos.core.suit.SpaceSuitMovement;
import net.distant.cosmos.core.capability.suit.SpaceSuitMovementProvider;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderLivingEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid=CosmosMod.MODID, bus=Mod.EventBusSubscriber.Bus.FORGE, value = {Dist.CLIENT})
public class SpaceSuitHitboxEvents {
    // draws the red hitbox for the suit when f3+b is on. vanilla box is axis aligned and cant rotate with the suit
    @SubscribeEvent
    public static void renderHitbox(RenderLivingEvent.Post<?, ?> event){
        if(!(event.getEntity() instanceof Player player) || player.isInvisible()) return;

        if(!Minecraft.getInstance().getEntityRenderDispatcher().shouldRenderHitBoxes()) return;

        // no hitbox while the suit is drawn in a menu (inventory preview and stuff)
        if(SpaceSuitMenuState.isRendering() || !SpaceSuitMovement.isActive(player)) return;
        player.getCapability(SpaceSuitMovementProvider.CAPABILITY).ifPresent(suitCap -> {
            PoseStack poseStack = event.getPoseStack();

            // swimming uses the head center, otherwise the body center. box size also changes with swimming (see SpaceSuitGeometry)
            Vec3 hitboxMid = suitCap.isSwimming()
                    ? SpaceSuitGeometry.getHeadCenter(player, event.getPartialTick())
                    : SpaceSuitGeometry.getBodyCenter(player, event.getPartialTick());
            float halfWidth = (float)SpaceSuitGeometry.getBoxHalfWidth(suitCap.isSwimming());
            float halfHt = (float)SpaceSuitGeometry.getBoxHalfHeight(suitCap.isSwimming());

            poseStack.pushPose();
            poseStack.translate(hitboxMid.x, hitboxMid.y, hitboxMid.z);

            // rotate AFTER translating to the center so the box spins around its own middle
            poseStack.mulPose(SpaceSuitGeometry.getBoxFrame(player, event.getPartialTick()));
            // same call vanilla uses for entity hitboxes (found it in EntityRenderDispatcher.renderHitbox), red so it stands out
            LevelRenderer.renderLineBox(poseStack, event.getMultiBufferSource().getBuffer(RenderType.lines()),
                    -halfWidth, -halfHt, -halfWidth, halfWidth, halfHt, halfWidth,
                    1.0F,0.2F, 0.2F, 1.0F);
            poseStack.popPose();
        });
    }
}
