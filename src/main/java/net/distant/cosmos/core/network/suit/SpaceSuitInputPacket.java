package net.distant.cosmos.core.network.suit;

import net.distant.cosmos.core.suit.SpaceSuitMovement;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import java.util.function.Supplier;

public class SpaceSuitInputPacket {
    // quat comps, the swim flag hides in the length. see SpaceSuitMovement.encodeInput
    public final float rotationX, rotationY, rotationZ, rotationW;
    public final boolean active;
    public final float thrustX,thrustY, thrustZ;
    public final boolean boosting, stabilizing;

    public SpaceSuitInputPacket(Quaternionf rotation, boolean active) {
        this(rotation, active, new Vector3f(), false, false);
    }
    public SpaceSuitInputPacket(Quaternionf rotation, boolean active, Vector3f thrust, boolean boosting, boolean stabilizing) {
        this.rotationX = rotation.x;
        this.rotationY=rotation.y;

        this.rotationZ = rotation.z;
        this.rotationW = rotation.w;
        this.active = active;
        this.thrustX=thrust.x;
        this.thrustY = thrust.y;

        this.thrustZ = thrust.z;
        this.boosting = boosting;

        this.stabilizing = stabilizing;
    }
    public static void encode(SpaceSuitInputPacket packet, FriendlyByteBuf buffer) {
        buffer.writeFloat(packet.rotationX);
        buffer.writeFloat(packet.rotationY);
        buffer.writeFloat(packet.rotationZ);
        buffer.writeFloat(packet.rotationW);

        buffer.writeBoolean(packet.active);

        buffer.writeFloat(packet.thrustX);
        buffer.writeFloat(packet.thrustY);
        buffer.writeFloat(packet.thrustZ);
        buffer.writeBoolean(packet.boosting);
        buffer.writeBoolean(packet.stabilizing);
    }
    public static SpaceSuitInputPacket decode(FriendlyByteBuf buffer){
        return new SpaceSuitInputPacket(
                new Quaternionf(buffer.readFloat(), buffer.readFloat(), buffer.readFloat(), buffer.readFloat()),
                buffer.readBoolean(),
                new Vector3f(buffer.readFloat(), buffer.readFloat(), buffer.readFloat()),
                buffer.readBoolean(),
                buffer.readBoolean());
    }
    public static void handle(SpaceSuitInputPacket packet, Supplier<NetworkEvent.Context> networkContext){
        networkContext.get().enqueueWork(() -> {
            ServerPlayer player = networkContext.get().getSender();

            if(player == null) return;
            // all the checking happens in applyRotation
            SpaceSuitMovement.applyRotation(player, packet);
        });
        networkContext.get().setPacketHandled(true);
    }
}
