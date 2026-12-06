package net.distant.cosmos.mixins.client.ship;

import net.distant.cosmos.core.ship.transfer.ShipHandoff;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.multiplayer.ClientPacketListener;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(ClientPacketListener.class)
public abstract class ClientPacketListenerRespawnScreenMixin {

    @Redirect(
            method = "handleRespawn",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/client/Minecraft;setScreen(Lnet/minecraft/client/gui/screens/Screen;)V"),
            require = 0
    )
    private void cosmos$skipLoadingScreen(Minecraft minecraft, Screen loadingScreen) {
        if (ShipHandoff.skipsScreens()){
            return;
        }

        minecraft.setScreen(loadingScreen);
    }
}
