package net.distant.cosmos.mixins.suit.living;

import net.distant.cosmos.core.suit.SpaceSuitMovement;
import net.distant.cosmos.core.client.body.SpaceSuitFlight;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LivingEntity.class)
public abstract class LivingEntityTravelMixin extends Entity {
    public LivingEntityTravelMixin(EntityType<?> type, Level entityLevel) {
        super(type, entityLevel);
    }
    @Inject(method = "travel", at = @At("HEAD"), cancellable = true)
    public void cosmos$spaceSuitTravel(Vec3 travelVector, CallbackInfo callbackInfo) {
        if (!((Object) this instanceof Player player)) return;

        if(!this.isControlledByLocalInstance()) return;

        if(!SpaceSuitMovement.isActive(player)) return;
        if (player.level().isClientSide){
            SpaceSuitFlight.travel(player);
        }
        callbackInfo.cancel();
    }
}
