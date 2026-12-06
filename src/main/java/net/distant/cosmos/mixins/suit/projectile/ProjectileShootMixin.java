package net.distant.cosmos.mixins.suit.projectile;

import net.distant.cosmos.core.suit.SpaceSuitGeometry;
import net.distant.cosmos.core.suit.SpaceSuitMovement;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Projectile.class)
public abstract class ProjectileShootMixin {
    @Shadow public abstract void shoot(double xValue, double yValue, double zValue, float velocity, float inaccuracy);

    @Inject(method = "shootFromRotation", at = @At("HEAD"), cancellable=true)
    private void cosmos$shootFromRotation(Entity shooter, float shooterPitch, float shooterYaw, float pitchOffset, float velocity,
                                          float inaccuracy, CallbackInfo callbackInfo) {
        if(!(shooter instanceof Player player) || !SpaceSuitMovement.isActive(player)) return;
        Projectile projectile = (Projectile) (Object) this;

        Vec3 muzzlePosition = player.getEyePosition().subtract(0.0D, 0.1D, 0.0D);
        projectile.setPos(muzzlePosition.x, muzzlePosition.y, muzzlePosition.z);
        projectile.xo = muzzlePosition.x;
        projectile.yo = muzzlePosition.y;
        projectile.zo = muzzlePosition.z;
        projectile.xOld = muzzlePosition.x;
        projectile.yOld = muzzlePosition.y;
        projectile.zOld = muzzlePosition.z;
        float pitchRadians=shooterPitch * Mth.DEG_TO_RAD;
        float yawRadians = shooterYaw * Mth.DEG_TO_RAD;

        Vec3 direction = SpaceSuitGeometry.toWorld(player,
                -Mth.sin(yawRadians) * Mth.cos(pitchRadians),
                -Mth.sin((shooterPitch + pitchOffset) * Mth.DEG_TO_RAD),
                Mth.cos(yawRadians) * Mth.cos(pitchRadians));
        this.shoot(direction.x, direction.y, direction.z, velocity, inaccuracy);

        Vec3 shooterMotion = player.getDeltaMovement();
        projectile.setDeltaMovement(projectile.getDeltaMovement().add(shooterMotion.x, player.onGround() ? 0.0D : shooterMotion.y, shooterMotion.z));
        callbackInfo.cancel();
    }
}
