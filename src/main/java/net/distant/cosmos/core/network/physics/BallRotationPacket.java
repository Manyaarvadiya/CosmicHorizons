package net.distant.cosmos.core.network.physics;

import net.distant.cosmos.core.network.CosmosNetworkHandler;
import net.distant.cosmos.core.physics.BallPhysics;
import net.distant.cosmos.core.physics.BallPhysicsRegistry;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.entity.Entity;
import net.minecraftforge.network.NetworkEvent;
import net.minecraftforge.network.PacketDistributor;

import java.util.function.Supplier;

public class BallRotationPacket {

    private final int entityId;
    private final float rotX;
    private final float rotY;
    private final float rotZ;

    public BallRotationPacket(int entityId, float rotX, float rotY, float rotZ) {
        this.entityId = entityId;
        this.rotX = rotX;
        this.rotY = rotY;
        this.rotZ = rotZ;
    }

    public static void send(Entity entity, BallPhysics physics){
        // server only, clients just receive
        if (entity.level().isClientSide()) return;

        CosmosNetworkHandler.INSTANCE.send(
                PacketDistributor.TRACKING_ENTITY.with(() -> entity),
                new BallRotationPacket(entity.getId(), physics.rotX, physics.rotY, physics.rotZ));
    }

    public static void encode(BallRotationPacket packet, FriendlyByteBuf buffer) {
        buffer.writeInt(packet.entityId);
        buffer.writeFloat(packet.rotX);
        buffer.writeFloat(packet.rotY);
        buffer.writeFloat(packet.rotZ);
    }
    public static BallRotationPacket decode(FriendlyByteBuf buffer) {
        return new BallRotationPacket(buffer.readInt(),buffer.readFloat(), buffer.readFloat(), buffer.readFloat());
    }

    public static void handle(BallRotationPacket packet,Supplier<NetworkEvent.Context> networkContext) {
        networkContext.get().enqueueWork(() -> {
            BallPhysics physics = BallPhysicsRegistry.clientGetOrCreate(packet.entityId);
            physics.setRotation(packet.rotX, packet.rotY, packet.rotZ);
            // freeze it so the client stops spinning the ball on its own after getting the server value
            physics.freezeRotation();
        });
        networkContext.get().setPacketHandled(true);
    }
}