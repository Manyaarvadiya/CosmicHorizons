package net.distant.cosmos.mixins.gravity;

import net.distant.cosmos.core.util.CosmosGravity;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.projectile.ThrownPotion;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ThrownPotion.class)
public abstract class ThrownPotionGravityMixin extends Entity {

    public ThrownPotionGravityMixin(EntityType<?> entityType, Level level) {
        super(entityType, level);
    }

    @Inject(method = "getGravity", at = @At("HEAD"), cancellable = true)
    public void cosmos$getGravity(CallbackInfoReturnable<Float> callbackInfoReturnable) {
        if (!CosmosGravity.isCosmosDimension(this)) return;
        callbackInfoReturnable.setReturnValue(0.05f * (float) CosmosGravity.getMultiplier(this));
    }
}