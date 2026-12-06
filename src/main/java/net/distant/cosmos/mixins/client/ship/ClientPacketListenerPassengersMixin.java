package net.distant.cosmos.mixins.client.ship;

import net.distant.cosmos.core.entity.ship.Spaceship;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.PacketUtils;
import net.minecraft.network.protocol.game.ClientboundSetPassengersPacket;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.List;

@Mixin(ClientPacketListener.class)
public abstract class ClientPacketListenerPassengersMixin {

    @Shadow
    private ClientLevel level;

    @Inject(method = "handleSetEntityPassengersPacket", at = @At("HEAD"), cancellable = true, require = 0)
    private void cosmos$keepSeated(ClientboundSetPassengersPacket passengersPacket, CallbackInfo callbackInfo) {
        PacketUtils.ensureRunningOnSameThread(passengersPacket, (ClientPacketListener) (Object) this, Minecraft.getInstance());
        if(!(this.level.getEntity(passengersPacket.getVehicle()) instanceof Spaceship ship)) {
            return;
        }

        int[] packetPassengerIds = passengersPacket.getPassengers();
        List<Entity> seatedPassengers = ship.getPassengers();

        if (packetPassengerIds.length == 0 || packetPassengerIds.length != seatedPassengers.size()) return;
        for(int i=0; i < packetPassengerIds.length; i++) {
            if (seatedPassengers.get(i).getId() != packetPassengerIds[i]) {
                return;
            }
        }

        // same riders in the same order, vanilla would only dismount and remount the pilot for nothing
        callbackInfo.cancel();
    }

    @Redirect(
            method = "handleSetEntityPassengersPacket",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/Gui;setOverlayMessage(Lnet/minecraft/network/chat/Component;Z)V"),
            require = 0
    )
    private void cosmos$skipDismountHint(Gui inGameHud, Component message, boolean animate){
        if (Minecraft.getInstance().player != null && Minecraft.getInstance().player.getVehicle() instanceof Spaceship){
            return;
        }

        inGameHud.setOverlayMessage(message, animate);
    }
}
