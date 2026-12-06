package net.distant.cosmos.mixins.gravity;

import net.distant.cosmos.core.util.CosmosGravity;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.projectile.ThrownExperienceBottle;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ThrownExperienceBottle.class)
public abstract class ThrownExperienceBottleGravityMixin extends Entity {

    public ThrownExperienceBottleGravityMixin(EntityType<?> entityType, Level level) {
        super(entityType, level);
    }

    @Inject(method = "getGravity", at = @At("HEAD"), cancellable = true)
    public void cosmos$getGravity(CallbackInfoReturnable<Float> callbackInfoReturnable) {
        if (!CosmosGravity.isCosmosDimension(this)) return;
        callbackInfoReturnable.setReturnValue(0.07f * (float) CosmosGravity.getMultiplier(this));
    }
}