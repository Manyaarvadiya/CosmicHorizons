package net.distant.cosmos.core.network.suit;

import net.distant.cosmos.core.client.suit.SpaceSuitClientHandlers;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;
import java.util.function.Supplier;

public class PlayerImpulsePacket {
    public final double impulseX, impulseY, impulseZ;
    public final double impulseCap;

    public PlayerImpulsePacket(double impulseX, double impulseY, double impulseZ, double impulseCap) {
        this.impulseX = impulseX;
        this.impulseY = impulseY;
        this.impulseZ=impulseZ;
        this.impulseCap = impulseCap;
    }
    public static void encode(PlayerImpulsePacket packet, FriendlyByteBuf buffer){
        buffer.writeDouble(packet.impulseX);
        buffer.writeDouble(packet.impulseY);

        buffer.writeDouble(packet.impulseZ);
        buffer.writeDouble(packet.impulseCap);
    }
    public static PlayerImpulsePacket decode(FriendlyByteBuf buffer) {
        return new PlayerImpulsePacket(buffer.readDouble(), buffer.readDouble(), buffer.readDouble(), buffer.readDouble());
    }
    public static void handle(PlayerImpulsePacket packet, Supplier<NetworkEvent.Context> networkContext){
        networkContext.get().enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> SpaceSuitClientHandlers.impulse(packet)));
        networkContext.get().setPacketHandled(true);
    }
}
