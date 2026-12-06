package net.distant.cosmos.mixins.client.ship;

import net.distant.cosmos.core.ship.transfer.ShipHandoff;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.protocol.game.ClientboundPlayerPositionPacket;
import net.minecraft.world.phys.Vec2;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ClientPacketListener.class)
public abstract class ClientPacketListenerLookMixin {

    @Inject(method = "handleMovePlayer", at = @At("RETURN"), require = 0)
    private void cosmos$keepDismountLook(ClientboundPlayerPositionPacket positionPacket, CallbackInfo callbackInfo){
        Vec2 savedLook = ShipHandoff.dismountLook();
        LocalPlayer player = Minecraft.getInstance().player;

        if(savedLook == null || player == null) return;

        player.setYRot(savedLook.x);
        player.yRotO = savedLook.x;
        player.setXRot(savedLook.y);
        player.xRotO = savedLook.y;
        player.yHeadRot = savedLook.x;
        player.yHeadRotO = savedLook.x;
        player.yBodyRot = savedLook.x;
        player.yBodyRotO = savedLook.x;
    }
}
