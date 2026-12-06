package net.distant.cosmos.mixins.suit.entity;

import net.distant.cosmos.core.suit.SpaceSuitBody;
import net.distant.cosmos.core.suit.SpaceSuitGeometry;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Entity.class)
public abstract class EntityCompactBodyMixin {
    @Inject(method = "getBbHeight", at = @At("RETURN"), cancellable = true)
    private void cosmos$modelHeight(CallbackInfoReturnable<Float> callbackInfoReturnable){
        if ((Object) this instanceof SpaceSuitBody body && body.cosmos$isCompact()) {
            callbackInfoReturnable.setReturnValue(SpaceSuitGeometry.STANDING_HEIGHT);
        }
    }

    @Inject(method = "makeBoundingBox", at = @At("HEAD"), cancellable=true)
    private void cosmos$bodyBox(CallbackInfoReturnable<AABB> callbackInfoReturnable) {
        if((Object) this instanceof Player player && (Object) this instanceof SpaceSuitBody body && body.cosmos$isCompact()) {
            callbackInfoReturnable.setReturnValue(SpaceSuitGeometry.getBodyBox(player));
        }
    }

    @Inject(method = "canEnterPose", at = @At("HEAD"), cancellable = true)
    private void cosmos$keepPose(Pose poseEntry, CallbackInfoReturnable<Boolean> callbackInfoReturnable) {
        if ((Object) this instanceof SpaceSuitBody body && body.cosmos$isCompact()) {
            callbackInfoReturnable.setReturnValue(true);
        }
    }
}
