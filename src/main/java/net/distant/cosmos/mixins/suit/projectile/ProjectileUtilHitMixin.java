package net.distant.cosmos.mixins.suit.projectile;

import net.distant.cosmos.core.ship.collision.SpaceshipHitDetection;
import net.distant.cosmos.core.suit.collision.SpaceSuitHitDetection;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.function.Predicate;

@Mixin(ProjectileUtil.class)
public abstract class ProjectileUtilHitMixin {

    @Inject(
            method = "getEntityHitResult(Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/phys/Vec3;Lnet/minecraft/world/phys/Vec3;Lnet/minecraft/world/phys/AABB;Ljava/util/function/Predicate;D)Lnet/minecraft/world/phys/EntityHitResult;",
            at = @At("RETURN"),
            cancellable = true,
            require = 0
    )
    private static void cosmos$pickOrientedBodies(Entity shooter, Vec3 rayStart, Vec3 rayEnd, AABB searchBox,
                                                  Predicate<Entity> entityFilter, double maxDistSqr,
                                                  CallbackInfoReturnable<EntityHitResult> callbackInfoReturnable) {
        Level shooterLevel = shooter.level();
        EntityHitResult suitHit = SpaceSuitHitDetection.merge(shooterLevel, shooter, rayStart, rayEnd, entityFilter, 0.0D, maxDistSqr, callbackInfoReturnable.getReturnValue());
        callbackInfoReturnable.setReturnValue(SpaceshipHitDetection.merge(shooterLevel, shooter, rayStart, rayEnd, entityFilter, 0.0D, maxDistSqr, suitHit));
    }


    @Inject(
            method = "getEntityHitResult(Lnet/minecraft/world/level/Level;Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/phys/Vec3;Lnet/minecraft/world/phys/Vec3;Lnet/minecraft/world/phys/AABB;Ljava/util/function/Predicate;F)Lnet/minecraft/world/phys/EntityHitResult;",
            at = @At("RETURN"),
            cancellable = true,
            require = 0
    )
    private static void cosmos$hitOrientedBodies(Level shooterLevel, Entity shooter, Vec3 rayStart, Vec3 rayEnd, AABB searchBox,
                                                 Predicate<Entity> entityFilter, float hitMargin,
                                                 CallbackInfoReturnable<EntityHitResult> callbackInfoReturnable) {
        EntityHitResult suitHit = SpaceSuitHitDetection.merge(shooterLevel, shooter, rayStart, rayEnd, entityFilter, hitMargin, Double.MAX_VALUE, callbackInfoReturnable.getReturnValue());
        callbackInfoReturnable.setReturnValue(SpaceshipHitDetection.merge(shooterLevel, shooter, rayStart, rayEnd, entityFilter, hitMargin, Double.MAX_VALUE, suitHit));
    }
}
