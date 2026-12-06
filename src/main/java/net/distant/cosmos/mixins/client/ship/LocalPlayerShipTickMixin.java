package net.distant.cosmos.mixins.client.ship;

import net.distant.cosmos.core.entity.ship.Spaceship;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(LocalPlayer.class)
public abstract class LocalPlayerShipTickMixin {

    @Redirect(
            method = "tick",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/Level;hasChunkAt(II)Z"),
            require = 0
    )
    private boolean cosmos$keepPilotTicking(Level currentLevel, int xValue, int zValue) {
        LocalPlayer player = (LocalPlayer) (Object) this;

        if (player.getVehicle() instanceof Spaceship ship && ship.isFlightMode()) {
            return true;
        }

        return currentLevel.hasChunkAt(xValue, zValue);
    }
}
