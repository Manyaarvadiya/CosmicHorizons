package net.distant.cosmos.mixins.client.suit.input;

import net.distant.cosmos.core.ship.SpaceshipRider;
import net.distant.cosmos.core.client.input.ship.SpaceShipInputState;
import net.distant.cosmos.core.suit.SpaceSuitMovement;
import net.distant.cosmos.core.client.input.suit.SpaceSuitInputState;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Entity.class)
public abstract class EntityTurnMixin {

    // same 0.15 vanilla multiplies the mouse delta with in Entity.turn, read it there
    private static final float TURN_SCALE = 0.15F;

    @Inject(method = "turn", at = @At("HEAD"), cancellable = true, require = 0)
    private void cosmos$smoothTurn(double mouseYaw, double mousePitch, CallbackInfo callbackInfo) {
        if (!((Object) this instanceof LocalPlayer player)) {
            return;
        }

        float yawStep = (float) mouseYaw*TURN_SCALE;
        float pitchStep = (float) mousePitch * TURN_SCALE;
        if (SpaceSuitMovement.isActive(player)) {
            SpaceSuitInputState.addLook(yawStep, pitchStep);
            callbackInfo.cancel();
            return;
        }
        if (SpaceshipRider.shipOf(player) != null && !SpaceShipInputState.isFreeLook()) {
            SpaceShipInputState.addLook(yawStep, pitchStep);
            callbackInfo.cancel();
        }
    }
}
