package net.distant.cosmos.mixins.suit.entity;

import net.distant.cosmos.core.entity.ship.Spaceship;
import net.distant.cosmos.core.ship.collision.SpaceshipCollision;
import net.distant.cosmos.core.suit.SpaceSuitMovement;
import net.distant.cosmos.core.suit.collision.SpaceSuitCollision;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Entity.class)
public abstract class EntityCollisionMixin {

    @Inject(method = "collide", at = @At("HEAD"), cancellable = true)
    private void cosmos$orientedCollide(Vec3 requestedMotion, CallbackInfoReturnable<Vec3> callbackInfoReturnable){
        Object collider = this;

        if (collider instanceof Player player && SpaceSuitMovement.isActive(player)) {
            callbackInfoReturnable.setReturnValue(SpaceSuitCollision.collide(player, requestedMotion));
            return;
        }
        if (collider instanceof Spaceship ship && ship.isFlightMode()){
            callbackInfoReturnable.setReturnValue(SpaceshipCollision.collide(ship, requestedMotion));
        }
    }
}
