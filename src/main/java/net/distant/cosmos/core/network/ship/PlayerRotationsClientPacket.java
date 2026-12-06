package net.distant.cosmos.core.network.ship;

import net.distant.cosmos.core.capability.ship.PlayerRotationsProvider;
import net.minecraft.client.Minecraft;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;
public class PlayerRotationsClientPacket {

    private final CompoundTag rotationsSaveTag;
    private final int targetEntityId;

    public PlayerRotationsClientPacket(CompoundTag packetPayloadTag,int targetEntityId) {
        this.rotationsSaveTag  = packetPayloadTag;
        this.targetEntityId = targetEntityId;
    }

    public static void encode(PlayerRotationsClientPacket packet, FriendlyByteBuf buffer){
        buffer.writeNbt(packet.rotationsSaveTag);
        buffer.writeInt(packet.targetEntityId);
    }
    public static PlayerRotationsClientPacket decode(FriendlyByteBuf buffer) {
        return new PlayerRotationsClientPacket(buffer.readNbt(), buffer.readInt());
    }

    public static void handle(PlayerRotationsClientPacket packet, Supplier<NetworkEvent.Context> networkContext){
        networkContext.get().enqueueWork(() -> {
            // uses Minecraft directly, ok bcs this packet only goes to clients
            Minecraft.getInstance().level.getEntity(packet.targetEntityId).getCapability(PlayerRotationsProvider.CAPABILITY).ifPresent(rotations->{
                rotations.deserializeNBT(packet.rotationsSaveTag);
            });
        });
        networkContext.get().setPacketHandled(true);
    }
}