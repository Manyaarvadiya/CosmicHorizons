package net.distant.cosmos.core.network.ship;

import net.distant.cosmos.core.entity.ship.Spaceship;
import net.distant.cosmos.core.ship.controller.SpaceshipController;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;
import org.joml.Quaternionf;

import java.util.function.Supplier;

public class SpaceshipInputPacket {

    private final CompoundTag shipInputTag;

    public SpaceshipInputPacket(CompoundTag packetPayloadTag) {
        this.shipInputTag = packetPayloadTag;
    }

    public static void encode(SpaceshipInputPacket packet,FriendlyByteBuf buffer){
        buffer.writeNbt(packet.shipInputTag);
    }

    public static SpaceshipInputPacket decode(FriendlyByteBuf buffer){
        return new SpaceshipInputPacket(buffer.readNbt());
    }

    public static void handle(SpaceshipInputPacket packet, Supplier<NetworkEvent.Context> networkContext){
        networkContext.get().enqueueWork(() -> {
            ServerPlayer player = networkContext.get().getSender();
            if (player == null || packet.shipInputTag == null){
                return;
            }

            if (player.getControlledVehicle() instanceof Spaceship spaceship) {
                spaceship.getController().setInput(packet.shipInputTag);

                // pilot rotation comes straight from the client, readRotation only checks its finite and normalizes it
                Quaternionf rotation = SpaceshipController.readRotation(packet.shipInputTag);
                if (rotation != null) {
                    spaceship.acceptPilotRotation(rotation);
                }
            }
        });
        networkContext.get().setPacketHandled(true);
    }
}
