package net.distant.cosmos.core.network.weather.meteor;

import net.distant.cosmos.core.client.weather.meteor.MeteorEntityRegistry;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public class MeteorPositionPacket {

    public final int entityId;
    public final double positionX, positionY, positionZ;
    // game time of the server when this was sent, used to line the position up
    public final long gameTime;

    public MeteorPositionPacket(int entityId, double positionX, double positionY, double positionZ, long gameTime) {
        this.entityId = entityId;
        this.positionX = positionX;
        this.positionY = positionY;
        this.positionZ = positionZ;
        this.gameTime = gameTime;
    }

    public static void encode(MeteorPositionPacket message, FriendlyByteBuf buffer) {
        buffer.writeInt(message.entityId);
        buffer.writeDouble(message.positionX);
        buffer.writeDouble(message.positionY);
        buffer.writeDouble(message.positionZ);
        buffer.writeLong(message.gameTime);
    }

    public static MeteorPositionPacket decode(FriendlyByteBuf buffer) {
        return new MeteorPositionPacket(buffer.readInt(), buffer.readDouble(), buffer.readDouble(), buffer.readDouble(), buffer.readLong());
    }

    public static void handle(MeteorPositionPacket message, Supplier<NetworkEvent.Context> context) {
        NetworkEvent.Context networkContext = context.get();
        networkContext.setPacketHandled(true);
        networkContext.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT,() -> () -> MeteorEntityRegistry.onPositionPacket(message)));
    }
}
