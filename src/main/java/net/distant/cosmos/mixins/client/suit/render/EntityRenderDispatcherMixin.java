package net.distant.cosmos.mixins.client.suit.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.distant.cosmos.core.entity.ship.Spaceship;
import net.distant.cosmos.core.ship.SpaceshipRider;
import net.distant.cosmos.core.client.render.entity.ship.SpaceshipHitboxRenderer;
import net.distant.cosmos.core.capability.suit.SpaceSuitMovementProvider;
import net.distant.cosmos.core.suit.SpaceSuitGeometry;
import net.distant.cosmos.core.suit.SpaceSuitMovement;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import com.mojang.math.Axis;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(EntityRenderDispatcher.class)
public abstract class EntityRenderDispatcherMixin {

    @Shadow
    public Camera camera;

    @Shadow
    private void renderFlame(PoseStack poseStack, MultiBufferSource buffers, Entity entity) {
        throw new AssertionError();
    }

    @Unique
    private boolean cosmos$inFlame;

    // vanilla draws one flat quad turned by the camera yaw at the feet, which is wrong once the suit tumbles.
    // here it is drawn 4 times around the body (a cross seen from every side) in the body frame
    @Inject(method = "renderFlame", at = @At("HEAD"), cancellable = true)
    private void cosmos$flameToBody(PoseStack poseStack, MultiBufferSource buffers, Entity entity, CallbackInfo callbackInfo) {
        if (cosmos$inFlame || !(entity instanceof Player player)) return;
        float partialTick = Minecraft.getInstance().getFrameTime();

        boolean suited = SpaceSuitMovement.isActive(player);
        Spaceship spaceship = suited ? null : SpaceshipRider.shipOf(player);
        if(!suited && spaceship == null) return;

        poseStack.pushPose();
        if (suited) {
            var suitMovement = player.getCapability(SpaceSuitMovementProvider.CAPABILITY).resolve().orElse(null);
            if(suitMovement == null){
                poseStack.popPose();
                return;
            }
            Vec3 bodyPivot = SpaceSuitGeometry.getBodyPivot(player, partialTick);
            poseStack.translate(bodyPivot.x, bodyPivot.y, bodyPivot.z);
            poseStack.mulPose(suitMovement.getBodyRot(partialTick));
            poseStack.translate(0.0D, -SpaceSuitGeometry.getBodyAnchorY(player), 0.0D);
        } else {
            poseStack.mulPose(SpaceshipRider.bodyRotation(spaceship, partialTick));
        }

        // body yaw like setupRotations, plus the camera yaw so the -camYaw vanilla adds cancels out
        float bodyYaw = Mth.rotLerp(partialTick, player.yBodyRotO, player.yBodyRot);
        poseStack.mulPose(Axis.YP.rotationDegrees(180.0F - bodyYaw + this.camera.getYRot()));

        // bbox is the tiny compact one in the suit, stretch the flame back up to body height
        float compactBoxHeight = entity.getBbHeight();
        float heightStretch = compactBoxHeight > 0.01F ? SpaceSuitGeometry.STANDING_HEIGHT / compactBoxHeight : 1.0F;
        poseStack.scale(1.2F, heightStretch, 1.2F);
        cosmos$inFlame = true;
        for(int i = 0; i < 4; i++) {
            poseStack.pushPose();
            poseStack.mulPose(Axis.YP.rotationDegrees(i * 90.0F));
            this.renderFlame(poseStack, buffers, entity);
            poseStack.popPose();
        }
        cosmos$inFlame = false;

        poseStack.popPose();
        callbackInfo.cancel();
    }

    @Inject(method = "renderHitbox", at = @At("HEAD"), cancellable = true)
    private static void cosmos$replaceDefaultHitbox(PoseStack poseStack, VertexConsumer consumer, Entity entity,
                                                    float partialTicks, CallbackInfo callbackInfo) {
        if (entity instanceof Player player
                && (SpaceSuitMovement.isActive(player) || SpaceshipRider.shipOf(player) != null)) {
            callbackInfo.cancel();
            return;
        }

        if(entity instanceof Spaceship ship && ship.isFlightMode()){
            SpaceshipHitboxRenderer.render(poseStack, consumer, ship, partialTicks);
            callbackInfo.cancel();
        }
    }
}
