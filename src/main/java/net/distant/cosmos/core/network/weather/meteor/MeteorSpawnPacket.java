package net.distant.cosmos.core.network.weather.meteor;

import net.distant.cosmos.core.client.weather.meteor.MeteorEntityRegistry;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public class MeteorSpawnPacket {

    public final int entityId;
    public final double spawnX,spawnY, spawnZ;
    public final float dirX, dirY, dirZ;
    public final float spawnYf;
    // enum ordinal over the wire,reordering the enum breaks things. bump the protocol if you touch it
    public final int typeOrdinal;
    // so a client that joins late starts the meteor at the right spot
    public final int ticksSinceSpawn;
    public final boolean atmosphere;

    public MeteorSpawnPacket(int entityId, double spawnX, double spawnY, double spawnZ,
                             float dirX,float dirY, float dirZ, float spawnYf,
                             int typeOrdinal, int ticksSinceSpawn, boolean atmosphere) {
        this.entityId = entityId;
        this.spawnX = spawnX;
        this.spawnY = spawnY;
        this.spawnZ = spawnZ;
        this.dirX = dirX;
        this.dirY = dirY;
        this.dirZ=dirZ;
        this.spawnYf = spawnYf;
        this.typeOrdinal = typeOrdinal;
        this.ticksSinceSpawn = ticksSinceSpawn;
        this.atmosphere = atmosphere;
    }

    public static void encode(MeteorSpawnPacket message, FriendlyByteBuf buffer) {
        buffer.writeInt(message.entityId);
        buffer.writeDouble(message.spawnX);
        buffer.writeDouble(message.spawnY);
        buffer.writeDouble(message.spawnZ);
        buffer.writeFloat(message.dirX);
        buffer.writeFloat(message.dirY);
        buffer.writeFloat(message.dirZ);
        buffer.writeFloat(message.spawnYf);
        buffer.writeInt(message.typeOrdinal);
        buffer.writeInt(message.ticksSinceSpawn);
        buffer.writeBoolean(message.atmosphere);
    }

    public static MeteorSpawnPacket decode(FriendlyByteBuf buffer) {
        return new MeteorSpawnPacket(buffer.readInt(),
                buffer.readDouble(), buffer.readDouble(), buffer.readDouble(),
                buffer.readFloat(), buffer.readFloat(), buffer.readFloat(), buffer.readFloat(),
                buffer.readInt(), buffer.readInt(), buffer.readBoolean());
    }

    public static void handle(MeteorSpawnPacket message, Supplier<NetworkEvent.Context> context) {
        NetworkEvent.Context networkContext = context.get();
        networkContext.setPacketHandled(true);
        networkContext.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> MeteorEntityRegistry.onSpawnPacket(message)));
    }
}
