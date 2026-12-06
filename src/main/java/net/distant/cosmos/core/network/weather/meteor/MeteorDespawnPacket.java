package net.distant.cosmos.core.network.weather.meteor;

import net.distant.cosmos.core.client.weather.meteor.MeteorEntityRegistry;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public class MeteorDespawnPacket {

    public final int entityId;

    public MeteorDespawnPacket(int entityId) {
        this.entityId = entityId;
    }

    public static void encode(MeteorDespawnPacket message, FriendlyByteBuf buffer) {
        buffer.writeInt(message.entityId);
    }

    public static MeteorDespawnPacket decode(FriendlyByteBuf buffer) {
        return new MeteorDespawnPacket(buffer.readInt());
    }

    public static void handle(MeteorDespawnPacket message, Supplier<NetworkEvent.Context> context) {
        NetworkEvent.Context networkContext = context.get();
        networkContext.setPacketHandled(true);
        networkContext.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> MeteorEntityRegistry.onDespawnPacket(message.entityId)));
    }
}
