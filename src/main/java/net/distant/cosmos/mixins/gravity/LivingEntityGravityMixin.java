package net.distant.cosmos.mixins.gravity;

import net.distant.cosmos.core.util.CosmosGravity;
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
public abstract class LivingEntityGravityMixin extends Entity {

    private boolean cosmos$wasFlying = false;

    public LivingEntityGravityMixin(EntityType<?> type, Level level) {
        super(type, level);
    }

    @Inject(method = "travel", at = @At("TAIL"))
    public void cosmos$travel(Vec3 travelVector, CallbackInfo callbackInfo) {
        if (!CosmosGravity.isCosmosDimension(this)) return;

        LivingEntity entity = (LivingEntity) (Object) this;

        boolean flying = false;
        if (entity instanceof Player player) {
            flying = player.getAbilities().flying;
        }

        boolean justStoppedFlying = cosmos$wasFlying && !flying;
        cosmos$wasFlying = flying;

        if (flying) return;
        if (justStoppedFlying) return;

        if (this.isInWater()) return;
        if (this.isInLava()) return;
        if (entity.isFallFlying()) return;

        double mult = CosmosGravity.getMultiplier(entity);
        if (mult == 1.0) return;

        Vec3 velocity = this.getDeltaMovement();
        this.setDeltaMovement(velocity.x(), velocity.y() + 0.08 - (0.08 * mult), velocity.z());

        if (!this.onGround() && this.fallDistance > 0f) {
            double fallingSpeed = -Math.min(0.0, velocity.y());
            if (fallingSpeed > 0) {
                float excess = (float) (fallingSpeed * (1.0 - mult));
                this.fallDistance = Math.max(0f, this.fallDistance - excess);
            }
        }
    }
}