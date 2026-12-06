package net.distant.cosmos.core.network.weather.storm;

import net.distant.cosmos.core.client.weather.storm.StormRenderHandler;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public class StormRipPacket {

    // writeByte count, so more than this would just wrap anyway
    private static final int MAX_STATES = 8;

    public final int[] states;

    public StormRipPacket(int[] states) {
        this.states = states;
    }

    public static void encode(StormRipPacket message, FriendlyByteBuf buffer) {
        int stateCount = Math.min(message.states.length, MAX_STATES);
        buffer.writeByte(stateCount);
        for (int i = 0; i < stateCount; i++) buffer.writeVarInt(message.states[i]);
    }

    public static StormRipPacket decode(FriendlyByteBuf buffer) {
        int stateCount = Math.min(buffer.readByte(), MAX_STATES);
        int[] states = new int[stateCount];
        for (int i = 0; i < stateCount; i++) states[i] = buffer.readVarInt();
        return new StormRipPacket(states);
    }
    public static void handle(StormRipPacket message, Supplier<NetworkEvent.Context> context) {
        NetworkEvent.Context networkContext = context.get();
        networkContext.setPacketHandled(true);
        networkContext.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> StormRenderHandler.onRip(message.states)));
    }
}
