package net.distant.cosmos.core.network.suit;

import net.distant.cosmos.core.client.suit.SpaceSuitClientHandlers;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import java.util.function.Supplier;

public class SpaceSuitRestorePacket {
    // sent on login so the suit comes back in the same pose, see SpaceSuitBodyEvents
    public final float rotationX, rotationY, rotationZ, rotationW;
    public final boolean swimming;
    public final float proneAngle;
    public final float crawlX, crawlY, crawlZ;

    public SpaceSuitRestorePacket(Quaternionf rotation, boolean swimming, float proneAngle, Vector3f crawl){
        this.rotationX = rotation.x;
        this.rotationY = rotation.y;
        this.rotationZ = rotation.z;
        this.rotationW = rotation.w;

        this.swimming = swimming;
        this.proneAngle  = proneAngle;
        this.crawlX = crawl.x;
        this.crawlY = crawl.y;
        this.crawlZ = crawl.z;
    }
    public static void encode(SpaceSuitRestorePacket packet, FriendlyByteBuf buffer) {
        buffer.writeFloat(packet.rotationX);

        buffer.writeFloat(packet.rotationY);
        buffer.writeFloat(packet.rotationZ);
        buffer.writeFloat(packet.rotationW);
        buffer.writeBoolean(packet.swimming);
        buffer.writeFloat(packet.proneAngle);

        buffer.writeFloat(packet.crawlX);
        buffer.writeFloat(packet.crawlY);
        buffer.writeFloat(packet.crawlZ);
    }
    public static SpaceSuitRestorePacket decode(FriendlyByteBuf buffer) {
        return new SpaceSuitRestorePacket(
                new Quaternionf(buffer.readFloat(), buffer.readFloat(), buffer.readFloat(), buffer.readFloat()),
                buffer.readBoolean(),
                buffer.readFloat(),
                new Vector3f(buffer.readFloat(), buffer.readFloat(), buffer.readFloat()));
    }
    public static void handle(SpaceSuitRestorePacket packet, Supplier<NetworkEvent.Context> networkContext) {
        // client class stays behind the lambda or the server crashes
        networkContext.get().enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> SpaceSuitClientHandlers.restore(packet)));

        networkContext.get().setPacketHandled(true);
    }
}
