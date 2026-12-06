package net.distant.cosmos.mixins.suit.entity;

import net.distant.cosmos.core.suit.SpaceSuitGeometry;
import net.distant.cosmos.core.suit.SpaceSuitMovement;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Entity.class)
public abstract class EntityViewVectorMixin {
    @Inject(method = "calculateViewVector", at = @At("HEAD"), cancellable=true)
    private void cosmos$spaceSuitViewVector(float pitchDegrees, float yawDegrees, CallbackInfoReturnable<Vec3> callbackInfoReturnable) {
        if (!((Object) this instanceof Player player) || !SpaceSuitMovement.isActive(player)) return;

        callbackInfoReturnable.setReturnValue(SpaceSuitGeometry.rotateLook(player, pitchDegrees, yawDegrees));
    }
}
