package net.distant.cosmos.core.network.universe;

import net.distant.cosmos.CosmosMod;
import net.distant.cosmos.api.universe.data.StarScape;
import net.distant.cosmos.api.universe.data.object.Planet;
import net.distant.cosmos.core.entity.ship.Spaceship;
import net.distant.cosmos.core.ship.transfer.ArrivalPoints;
import net.distant.cosmos.core.ship.transfer.ShipTransfer;
import net.distant.cosmos.core.universe.PlanetEntry;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.NetworkEvent;
import org.joml.Vector3f;

import java.util.function.Supplier;

public class TeleportRequestPacket {

    private final String targetDimensionId;

    public TeleportRequestPacket(String targetDimensionId) {
        this.targetDimensionId = targetDimensionId;
    }


    public static void encode(TeleportRequestPacket packet, FriendlyByteBuf buffer){
        buffer.writeUtf(packet.targetDimensionId);
    }

    public static TeleportRequestPacket decode(FriendlyByteBuf buffer) {
        return new TeleportRequestPacket(buffer.readUtf());
    }

    public static void handle(TeleportRequestPacket packet, Supplier<NetworkEvent.Context> networkContext){
        networkContext.get().enqueueWork(() -> {
            ServerPlayer player = networkContext.get().getSender();

            // ships go through the landing packet, this one is for walking
            if (player == null || player.getVehicle() instanceof Spaceship || ShipTransfer.isTransferring(player)) {
                return;
            }
            MinecraftServer server = player.getServer();

            if (server == null) {
                return;
            }

            String currentDimensionId = player.level().dimension().location().toString();
            StarScape starScape = net.distant.cosmos.api.universe.Cosmos.findStarScapeByDimension(currentDimensionId);

            if (starScape == null || !currentDimensionId.equals(starScape.dimensionId)) return;

            Planet target = PlanetEntry.findByDimension(starScape, packet.targetDimensionId);
            if (target == null){
                return;
            }


            Vector3f playerPos = player.position().toVector3f();

            // same zone check as the landing one
            if (!PlanetEntry.inside(target, playerPos, false)){
                CosmosMod.LOGGER.warn("[CosmosMod] Rejected teleport request from "
                        + player.getName().getString() + ": not inside " + packet.targetDimensionId);
                return;
            }

            ResourceLocation dimLocation = ResourceLocation.tryParse(packet.targetDimensionId);

            if(dimLocation == null){
                return;
            }

            ServerLevel tgtLevel = server.getLevel(
                    ResourceKey.create(Registries.DIMENSION,dimLocation));

            if(tgtLevel == null) return;
            Vec3 arrival = ArrivalPoints.arrival(target, tgtLevel);

            if (!ShipTransfer.isReady(tgtLevel, arrival)){
                ShipTransfer.hold(tgtLevel, arrival);
                // chunks not ready, queued until they are
                ShipTransfer.queuePlayer(player, tgtLevel, arrival);
                return;
            }

            ShipTransfer.sendPlayer(player, tgtLevel, arrival);
        });
        networkContext.get().setPacketHandled(true);
    }
}
