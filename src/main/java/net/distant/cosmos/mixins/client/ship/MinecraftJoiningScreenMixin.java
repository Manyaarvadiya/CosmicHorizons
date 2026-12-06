package net.distant.cosmos.mixins.client.ship;

import net.distant.cosmos.core.ship.transfer.ShipHandoff;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(Minecraft.class)
public abstract class MinecraftJoiningScreenMixin {


    @Shadow
    protected abstract void updateScreenAndTick(Screen screen);

    @Redirect(
            method = "setLevel",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/client/Minecraft;updateScreenAndTick(Lnet/minecraft/client/gui/screens/Screen;)V"),
            require = 0
    )
    private void cosmos$skipJoiningScreen(Minecraft minecraft, Screen joiningScreen) {
        if(ShipHandoff.skipsScreens()) {
            return;
        }

        this.updateScreenAndTick(joiningScreen);
    }
}
