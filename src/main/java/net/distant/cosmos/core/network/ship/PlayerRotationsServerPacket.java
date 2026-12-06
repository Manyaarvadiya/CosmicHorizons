package net.distant.cosmos.core.network.ship;

import net.distant.cosmos.core.network.CosmosNetworkHandler;
import net.distant.cosmos.core.capability.ship.PlayerRotationsProvider;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public class PlayerRotationsServerPacket {

    private final CompoundTag rotationsSaveTag;

    public PlayerRotationsServerPacket(CompoundTag packetPayloadTag) {
        this.rotationsSaveTag = packetPayloadTag;
    }

    public static void encode(PlayerRotationsServerPacket packet,FriendlyByteBuf buffer) {
        buffer.writeNbt(packet.rotationsSaveTag);
    }

    public static PlayerRotationsServerPacket decode(FriendlyByteBuf buffer){
        return new PlayerRotationsServerPacket(buffer.readNbt());
    }


    public static void handle(PlayerRotationsServerPacket packet, Supplier<NetworkEvent.Context> networkContext){
        networkContext.get().enqueueWork(() -> {
            // no null check on the sender
            ServerPlayer player = networkContext.get().getSender();
            player.getCapability(PlayerRotationsProvider.CAPABILITY).ifPresent(rotations -> {
                rotations.deserializeNBT(packet.rotationsSaveTag);
                // sends to everyone in the level incl. the sender
                for (ServerPlayer otherGuy : ((ServerLevel) player.level()).players())
                    CosmosNetworkHandler.INSTANCE.sendTo(new PlayerRotationsClientPacket(packet.rotationsSaveTag, player.getId()), otherGuy.connection.connection, NetworkDirection.PLAY_TO_CLIENT);
            });
        });
        networkContext.get().setPacketHandled(true);
    }
}