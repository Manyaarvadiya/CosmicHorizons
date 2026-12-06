package net.distant.cosmos.mixins.client.suit.input;

import net.distant.cosmos.core.suit.SpaceSuitMovement;
import net.minecraft.client.player.LocalPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LocalPlayer.class)
public abstract class LocalPlayerClosestSpaceMixin {
    @Inject(method = "moveTowardsClosestSpace", at = @At("HEAD"), cancellable = true, require = 0)
    private void cosmos$keepVelocity(double xValue, double zValue, CallbackInfo callbackInfo){
        if (SpaceSuitMovement.isActive((LocalPlayer) (Object) this)) {
            callbackInfo.cancel();
        }
    }
}
