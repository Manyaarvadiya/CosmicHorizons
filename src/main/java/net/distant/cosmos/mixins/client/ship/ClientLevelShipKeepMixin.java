package net.distant.cosmos.mixins.client.ship;

import net.distant.cosmos.core.entity.ship.Spaceship;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import javax.annotation.Nullable;

@Mixin(ClientLevel.class)
public abstract class ClientLevelShipKeepMixin {

    @Shadow
    @Nullable
    public abstract Entity getEntity(int id);

    // a ship the local pilot is flying doesnt get removed right away, deferRemoval waits in case the same ship comes back (dimension handoff)
    @Inject(method = "removeEntity", at = @At("HEAD"), cancellable = true, require = 0)
    private void cosmos$keepPilotedShip(int entityId, Entity.RemovalReason removalReason, CallbackInfo callbackInfo) {
        if (removalReason != Entity.RemovalReason.DISCARDED) {
            return;
        }

        if (this.getEntity(entityId) instanceof Spaceship ship && cosmos$isFlownLocally(ship)) {
            ship.deferRemoval();
            callbackInfo.cancel();
        }
    }

    @Inject(method = "putNonPlayerEntity", at = @At("HEAD"), cancellable = true, require = 0)
    private void cosmos$ignoreRespawn(int entityId, Entity entity, CallbackInfo callbackInfo){
        if (this.getEntity(entityId) instanceof Spaceship ship && ship != entity && ship.isRemovalDeferred()) {
            ship.keepAlive();
            callbackInfo.cancel();
        }
    }

    @Unique
    private static boolean cosmos$isFlownLocally(Spaceship spaceship) {
        LocalPlayer player = Minecraft.getInstance().player;
        return player != null && player.getVehicle() == spaceship && spaceship.isFlightMode();
    }
}
