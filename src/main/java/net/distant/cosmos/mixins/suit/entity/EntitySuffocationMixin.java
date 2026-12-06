package net.distant.cosmos.mixins.suit.entity;

import net.distant.cosmos.core.suit.SpaceSuitMovement;
import net.distant.cosmos.core.suit.collision.SpaceSuitCollision;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Entity.class)
public abstract class EntitySuffocationMixin {
    @Inject(method = "isInWall", at = @At("HEAD"), cancellable = true)
    private void cosmos$eyeInWall(CallbackInfoReturnable<Boolean> callbackInfoReturnable){
        if(!((Object) this instanceof Player player) || !SpaceSuitMovement.isActive(player)) return;

        callbackInfoReturnable.setReturnValue(SpaceSuitCollision.isEyeBuried(player));
    }
}
