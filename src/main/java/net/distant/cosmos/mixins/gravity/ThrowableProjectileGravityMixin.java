package net.distant.cosmos.mixins.gravity;

import net.distant.cosmos.core.util.CosmosGravity;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.projectile.ThrowableProjectile;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ThrowableProjectile.class)
public abstract class ThrowableProjectileGravityMixin extends Entity {

    public ThrowableProjectileGravityMixin(EntityType<?> entityType, Level level) {
        super(entityType, level);
    }

    @Inject(method = "getGravity", at = @At("HEAD"), cancellable = true)
    public void cosmos$getGravity(CallbackInfoReturnable<Float> callbackInfoReturnable) {
        if (!CosmosGravity.isCosmosDimension(this)) return;
        callbackInfoReturnable.setReturnValue(0.03f * (float) CosmosGravity.getMultiplier(this));
    }
}