package net.distant.cosmos.core.network.physics;

import net.distant.cosmos.core.network.CosmosNetworkHandler;
import net.distant.cosmos.core.physics.BallPhysics;
import net.distant.cosmos.core.physics.BallPhysicsRegistry;
import net.distant.cosmos.core.physics.grenade.GrenadePhase;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.entity.Entity;
import net.minecraftforge.network.NetworkEvent;
import net.minecraftforge.network.PacketDistributor;

import java.util.function.Supplier;

public class BlackholeStatePacket {

    private final int entityId;
    private final float rotX;
    private final float rotY;
    private final float rotZ;
    private final GrenadePhase phase;
    private final int phaseTicks;
    private final float scale;

    public BlackholeStatePacket(int entityId, float rotX, float rotY, float rotZ, GrenadePhase phase, int phaseTicks, float scale) {
        this.entityId = entityId;
        this.rotX = rotX;
        this.rotY = rotY;
        this.rotZ = rotZ;
        this.phase = phase;
        this.phaseTicks = phaseTicks;
        this.scale = scale;
    }

    // the grenade phase never left the server on a dedicated one, only rotation did (and only for charges). so the client had nothing to draw the hole with, which is why it froze as a ball
    public static void send(Entity entity, BallPhysics physics) {
        if(entity.level().isClientSide()) return;
        CosmosNetworkHandler.INSTANCE.send(
                PacketDistributor.TRACKING_ENTITY.with(() -> entity),
                new BlackholeStatePacket(entity.getId(), physics.rotX, physics.rotY, physics.rotZ,
                        physics.grenadePhase, physics.phaseTicks, physics.blackholeScale));
    }

    public static void encode(BlackholeStatePacket packet, FriendlyByteBuf buffer){
        buffer.writeInt(packet.entityId);
        buffer.writeFloat(packet.rotX);
        buffer.writeFloat(packet.rotY);
        buffer.writeFloat(packet.rotZ);
        buffer.writeEnum(packet.phase);
        buffer.writeVarInt(packet.phaseTicks);
        buffer.writeFloat(packet.scale);
    }
    public static BlackholeStatePacket decode(FriendlyByteBuf buffer) {
        return new BlackholeStatePacket(buffer.readInt(), buffer.readFloat(), buffer.readFloat(), buffer.readFloat(),
                buffer.readEnum(GrenadePhase.class), buffer.readVarInt(), buffer.readFloat());
    }

    public static void handle(BlackholeStatePacket packet, Supplier<NetworkEvent.Context> networkContext) {
        networkContext.get().enqueueWork(() -> {
            // singleplayer already mirrors the server copy every tick, applying this on top would flatten the interpolation
            if (BallPhysicsRegistry.get(packet.entityId) != null) return;

            BallPhysics physics = BallPhysicsRegistry.clientGetOrCreate(packet.entityId);
            physics.receive(packet.rotX, packet.rotY, packet.rotZ, packet.phase, packet.phaseTicks, packet.scale);
        });
        networkContext.get().setPacketHandled(true);
    }
}
