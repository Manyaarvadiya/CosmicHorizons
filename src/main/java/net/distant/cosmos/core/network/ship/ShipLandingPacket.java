package net.distant.cosmos.core.network.ship;

import net.distant.cosmos.CosmosMod;
import net.distant.cosmos.api.universe.Cosmos;
import net.distant.cosmos.api.universe.data.StarScape;
import net.distant.cosmos.api.universe.data.object.Planet;
import net.distant.cosmos.core.entity.ship.Spaceship;
import net.distant.cosmos.core.ship.transfer.ArrivalPoints;
import net.distant.cosmos.core.ship.transfer.ShipTransfer;
import net.distant.cosmos.core.universe.PlanetEntry;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public class ShipLandingPacket {

    // server takes 0.9, client waits for 0.99 before it sends, so a bit of lag is fine
    private static final float READY_LEVEL = 0.9F;

    private final String targetDimensionId;
    private final int faceIndex;

    public ShipLandingPacket(String targetDimensionId, int faceIndex) {
        this.targetDimensionId = targetDimensionId;
        this.faceIndex = faceIndex;
    }

    public static void encode(ShipLandingPacket packet, FriendlyByteBuf buffer){
        buffer.writeUtf(packet.targetDimensionId);
        buffer.writeVarInt(packet.faceIndex);
    }

    public static ShipLandingPacket decode(FriendlyByteBuf buffer) {
        return new ShipLandingPacket(buffer.readUtf(), buffer.readVarInt());
    }

    public static void handle(ShipLandingPacket packet, Supplier<NetworkEvent.Context> networkContext) {
        networkContext.get().enqueueWork(() -> {
            ServerPlayer player = networkContext.get().getSender();

            // only the pilot can ask for a landing
            if(player == null || !(player.getControlledVehicle() instanceof Spaceship ship)) {
                return;
            }

            MinecraftServer server = player.getServer();

            if (server == null) {
                return;
            }

            String curDimensionId = player.level().dimension().location().toString();
            StarScape starScape = Cosmos.findStarScapeByDimension(curDimensionId);

            if (starScape == null || !curDimensionId.equals(starScape.dimensionId)) {
                return;
            }

            Planet target = PlanetEntry.findByDimension(starScape, packet.targetDimensionId);

            if(target == null) {
                return;
            }

            // dont trust the client, check the ship is really in the planet zone
            if (!PlanetEntry.inside(target, ship.position().toVector3f(), false) || ship.getLandingLevel() < READY_LEVEL) {
                CosmosMod.LOGGER.warn("[CosmosMod] Rejected landing request from "
                        + player.getName().getString() + ": not ready for " + packet.targetDimensionId);
                return;
            }

            ServerLevel targetLevel = ShipTransfer.levelOf(server, packet.targetDimensionId);

            if(targetLevel == null) {
                return;
            }

            Vec3 arrival=ArrivalPoints.arrival(target, targetLevel);

            if (!ShipTransfer.isReady(targetLevel, arrival)) {
                // target chunks not ready yet, hold them and queue it. ShipTransfer finishes it later
                ShipTransfer.hold(targetLevel, arrival);
                ShipTransfer.queueLanding(player, ship, packet.targetDimensionId, packet.faceIndex);
                return;
            }

            ShipTransfer.transfer(player, ship, targetLevel, arrival, ArrivalPoints.landingAlignment(target, ship.position(), packet.faceIndex));
        });
        networkContext.get().setPacketHandled(true);
    }
}
