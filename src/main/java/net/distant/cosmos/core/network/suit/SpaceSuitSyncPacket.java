package net.distant.cosmos.core.network.suit;

import net.distant.cosmos.core.client.suit.SpaceSuitClientHandlers;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import java.util.function.Supplier;

public class SpaceSuitSyncPacket {
    // tracking players get this every time the suit input changes
    public final int entityId;
    public final float rotationX,rotationY, rotationZ, rotationW;
    public final float thrustX, thrustY, thrustZ;
    public final boolean boosting,stabilizing;

    public SpaceSuitSyncPacket(int entityId, Quaternionf rotation) {
        this(entityId, rotation, new Vector3f(), false, false);
    }
    public SpaceSuitSyncPacket(int entityId, Quaternionf rotation, Vector3f thrust, boolean boosting, boolean stabilizing) {
        this.entityId = entityId;
        this.rotationX = rotation.x;

        this.rotationY = rotation.y;
        this.rotationZ = rotation.z;
        this.rotationW = rotation.w;
        this.thrustX = thrust.x;
        this.thrustY = thrust.y;

        this.thrustZ = thrust.z;
        this.boosting = boosting;
        this.stabilizing = stabilizing;
    }
    public static void encode(SpaceSuitSyncPacket packet, FriendlyByteBuf buffer) {
        buffer.writeInt(packet.entityId);

        buffer.writeFloat(packet.rotationX);
        buffer.writeFloat(packet.rotationY);
        buffer.writeFloat(packet.rotationZ);
        buffer.writeFloat(packet.rotationW);
        buffer.writeFloat(packet.thrustX);
        buffer.writeFloat(packet.thrustY);

        buffer.writeFloat(packet.thrustZ);
        buffer.writeBoolean(packet.boosting);
        buffer.writeBoolean(packet.stabilizing);
    }
    public static SpaceSuitSyncPacket decode(FriendlyByteBuf buffer){
        return new SpaceSuitSyncPacket(
                buffer.readInt(),
                new Quaternionf(buffer.readFloat(), buffer.readFloat(), buffer.readFloat(), buffer.readFloat()),
                new Vector3f(buffer.readFloat(), buffer.readFloat(), buffer.readFloat()),
                buffer.readBoolean(),
                buffer.readBoolean());
    }
    public static void handle(SpaceSuitSyncPacket packet, Supplier<NetworkEvent.Context> networkContext) {
        // same lambda trick as the restore packet, keeps client stuff off the server
        networkContext.get().enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> SpaceSuitClientHandlers.sync(packet)));

        networkContext.get().setPacketHandled(true);
    }
}
