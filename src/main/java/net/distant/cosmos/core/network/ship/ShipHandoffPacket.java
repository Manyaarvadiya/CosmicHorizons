package net.distant.cosmos.core.network.ship;

import net.distant.cosmos.core.ship.transfer.ShipHandoff;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent;
import org.joml.Quaternionf;

import javax.annotation.Nullable;
import java.util.UUID;
import java.util.function.Supplier;

public class ShipHandoffPacket {

    private final UUID ship;
    private final Quaternionf align;
    private final boolean screensOnly;

    public ShipHandoffPacket() {
        this(null,null, false);
    }

    public ShipHandoffPacket(boolean screensOnly) {
        this(null, null, screensOnly);
    }

    public ShipHandoffPacket(@Nullable UUID ship, @Nullable Quaternionf align) {
        this(ship, align, false);
    }
    private ShipHandoffPacket(@Nullable UUID ship, @Nullable Quaternionf align, boolean screensOnly){
        this.ship = ship;
        this.align = align;
        this.screensOnly = screensOnly;
    }

    public static void encode(ShipHandoffPacket packet, FriendlyByteBuf buffer){
        // only sends uuid + quat when both are there, otherwise just the two flags
        boolean carries  = packet.ship != null && packet.align != null;

        buffer.writeBoolean(packet.screensOnly);
        buffer.writeBoolean(carries);

        if (!carries) return;
        buffer.writeUUID(packet.ship);
        buffer.writeFloat(packet.align.x);
        buffer.writeFloat(packet.align.y);
        buffer.writeFloat(packet.align.z);
        buffer.writeFloat(packet.align.w);
    }

    public static ShipHandoffPacket decode(FriendlyByteBuf buffer) {
        boolean screensOnly = buffer.readBoolean();

        // mirror of encode, no data = stop here
        if(!buffer.readBoolean()) {
            return new ShipHandoffPacket(screensOnly);
        }

        UUID ship = buffer.readUUID();

        return new ShipHandoffPacket(ship, new Quaternionf(buffer.readFloat(), buffer.readFloat(), buffer.readFloat(), buffer.readFloat()));
    }

    public static void handle(ShipHandoffPacket packet, Supplier<NetworkEvent.Context> networkContext) {
        networkContext.get().enqueueWork(() -> {
            // screens only = skip the screens, no ship stuff
            if (packet.screensOnly) {
                ShipHandoff.armScreens();
                return;
            }

            ShipHandoff.arm();


            if(packet.ship != null && packet.align != null){
                ShipHandoff.carry(packet.ship, packet.align);
            }
        });
        networkContext.get().setPacketHandled(true);
    }
}
