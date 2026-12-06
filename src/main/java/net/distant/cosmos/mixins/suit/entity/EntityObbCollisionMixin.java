package net.distant.cosmos.mixins.suit.entity;

import net.distant.cosmos.api.physics.obb.CosmosObbs;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Entity.class)
public abstract class EntityObbCollisionMixin {

    @Inject(method = "collide", at = @At("RETURN"), cancellable = true)
    private void cosmos$obbCollide(Vec3 requestedMotion, CallbackInfoReturnable<Vec3> callbackInfoReturnable){
        Entity collidingEntity = (Entity) (Object) this;
        Vec3 adjusted = CosmosObbs.collideEntity(collidingEntity, callbackInfoReturnable.getReturnValue());
        if(adjusted != callbackInfoReturnable.getReturnValue()) callbackInfoReturnable.setReturnValue(adjusted);
    }
}
