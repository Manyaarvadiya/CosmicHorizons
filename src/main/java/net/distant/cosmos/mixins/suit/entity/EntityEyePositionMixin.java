package net.distant.cosmos.mixins.suit.entity;

import net.distant.cosmos.core.suit.SpaceSuitGeometry;
import net.distant.cosmos.core.suit.SpaceSuitMovement;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Entity.class)
public abstract class EntityEyePositionMixin {
    @Inject(method = "getEyeY", at = @At("RETURN"), cancellable = true)
    private void cosmos$eyeY(CallbackInfoReturnable<Double> callbackInfoReturnable) {
        if(!((Object) this instanceof Player player) || !SpaceSuitMovement.isActive(player)) return;

        callbackInfoReturnable.setReturnValue(callbackInfoReturnable.getReturnValue() + SpaceSuitGeometry.getHeadOffset(player, 1.0F).y);
    }
    @Inject(method = "getEyePosition()Lnet/minecraft/world/phys/Vec3;", at = @At("RETURN"), cancellable = true)
    private void cosmos$eyePosition(CallbackInfoReturnable<Vec3> callbackInfoReturnable){
        if(!((Object) this instanceof Player player) || !SpaceSuitMovement.isActive(player)) return;
        Vec3 headOffset = SpaceSuitGeometry.getHeadOffset(player, 1.0F);
        callbackInfoReturnable.setReturnValue(new Vec3(player.getX() + headOffset.x, player.getEyeY(), player.getZ() + headOffset.z));
    }

    @Inject(method = "getEyePosition(F)Lnet/minecraft/world/phys/Vec3;", at = @At("RETURN"), cancellable = true)
    private void cosmos$eyePositionLerped(float partialTick, CallbackInfoReturnable<Vec3> callbackInfoReturnable) {
        if(!((Object) this instanceof Player player) || !SpaceSuitMovement.isActive(player)) return;
        callbackInfoReturnable.setReturnValue(callbackInfoReturnable.getReturnValue().add(SpaceSuitGeometry.getHeadOffset(player, partialTick)));
    }
}
