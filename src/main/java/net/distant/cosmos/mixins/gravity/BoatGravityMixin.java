package net.distant.cosmos.mixins.gravity;

import net.distant.cosmos.core.util.CosmosGravity;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.vehicle.Boat;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Boat.class)
public abstract class BoatGravityMixin extends Entity {

    public BoatGravityMixin(EntityType<?> entityType, Level level) {
        super(entityType, level);
    }

    @Inject(method = "floatBoat", at = @At("TAIL"))
    public void cosmos$floatBoat(CallbackInfo callbackInfo) {
        if (!CosmosGravity.isCosmosDimension(this)) return;
        double gravity = -0.04 * CosmosGravity.getMultiplier(this);
        Vec3 velocity = this.getDeltaMovement();
        this.setDeltaMovement(velocity.x(), velocity.y() + 0.04 + gravity, velocity.z());
    }
}