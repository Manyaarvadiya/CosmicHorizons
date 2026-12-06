package net.distant.cosmos.mixins.client.suit.render;

import com.mojang.blaze3d.vertex.PoseStack;
import net.distant.cosmos.core.entity.ship.Spaceship;
import net.distant.cosmos.core.ship.SpaceshipRider;
import net.distant.cosmos.core.suit.SpaceSuitGeometry;
import net.distant.cosmos.core.suit.SpaceSuitMovement;
import net.distant.cosmos.core.capability.suit.SpaceSuitMovementProvider;
import net.distant.cosmos.core.client.render.suit.SpaceSuitMenuState;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LivingEntityRenderer.class)
public abstract class LivingEntityRendererMixin {

    @Inject(method = "setupRotations", at = @At("HEAD"))
    private void cosmos$spaceRotations(LivingEntity entity, PoseStack poseStack, float ageInTicks,
                                       float rotationYaw, float partialTick, CallbackInfo callbackInfo) {
        if(SpaceSuitMenuState.isRendering() || !(entity instanceof Player player)) {
            return;
        }

        if (SpaceSuitMovement.isActive(player)) {
            player.getCapability(SpaceSuitMovementProvider.CAPABILITY).ifPresent(suitMovement -> {
                Vec3 bodyPivot = SpaceSuitGeometry.getBodyPivot(player, partialTick);
                poseStack.translate(bodyPivot.x, bodyPivot.y, bodyPivot.z);
                poseStack.mulPose(suitMovement.getBodyRot(partialTick));
                poseStack.translate(0.0D, -SpaceSuitGeometry.getBodyAnchorY(player), 0.0D);
            });
            return;
        }

        Spaceship spaceship = SpaceshipRider.shipOf(player);

        if (spaceship != null) {
            poseStack.mulPose(SpaceshipRider.bodyRotation(spaceship, partialTick));
        }
    }
}
