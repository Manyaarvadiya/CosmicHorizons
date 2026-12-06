package net.distant.cosmos.mixins.client.ship;

import net.distant.cosmos.core.entity.ship.Spaceship;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.level.entity.EntityTickList;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ClientLevel.class)
public abstract class ClientLevelShipTickMixin {

    @Shadow
    @Final
    private EntityTickList tickingEntities;

    @Inject(method = "tickEntities", at = @At("TAIL"), require = 0)
    private void cosmos$tickPilotedShip(CallbackInfo callbackInfo) {
        ClientLevel clientLevel = (ClientLevel) (Object) this;
        LocalPlayer player = Minecraft.getInstance().player;

        if(player == null || player.level() != clientLevel) {
            return;
        }

        if (!(player.getVehicle() instanceof Spaceship ship) || !ship.isFlightMode() || ship.isRemoved() || this.tickingEntities.contains(ship)) {
            return;
        }

        clientLevel.guardEntityTick(clientLevel::tickNonPassenger, ship);
    }
}
