package net.distant.cosmos.core.universe;


import net.distant.cosmos.api.universe.data.Body;
import net.distant.cosmos.api.universe.data.StarScape;
import net.distant.cosmos.core.entity.ship.Spaceship;
import net.distant.cosmos.core.ship.transfer.ArrivalPoints;
import net.distant.cosmos.core.ship.transfer.ShipTransfer;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.server.ServerStoppingEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = "cosmos", bus = Mod.EventBusSubscriber.Bus.FORGE)
public class CosmosEscapeHandler {

    @SubscribeEvent
    public static void onServerTick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        net.distant.cosmos.api.universe.Cosmos.onServerTick();
        ShipTransfer.tick(event.getServer());
    }

    @SubscribeEvent
    public static void onPlayerLoggedOut(PlayerEvent.PlayerLoggedOutEvent event) {
        ShipTransfer.forget(event.getEntity().getUUID());
    }

    @SubscribeEvent
    public static void onServerStopping(ServerStoppingEvent event) {
        ShipTransfer.clear();
    }

    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if(event.phase != TickEvent.Phase.END) return;
        if (!(event.player instanceof ServerPlayer player)) return;

        String dimensionId = player.level().dimension().location().toString();

        // preload runs even while transferring
        ShipTransfer.preload(player);

        if (ShipTransfer.isTransferring(player)) return;

        StarScape starScape = net.distant.cosmos.api.universe.Cosmos.findStarScapeByDimension(dimensionId);
        if (starScape == null || starScape.dimensionId == null) return;
        if(starScape.dimensionId.equals(dimensionId)) return;

        Body body = net.distant.cosmos.api.universe.Cosmos.findBodyByDimension(dimensionId);
        if(body == null || body.dimensionEscapeRadius <= 0f) return;
        // went above the escape height of this dimension = off to space
        if (player.getY() < body.dimensionEscapeRadius) return;


        ServerLevel targetLevel  = resolveLevel(player, starScape.dimensionId);
        if(targetLevel == null) return;

        boolean riding = player.getVehicle() instanceof Spaceship ship && ship.getControllingPassenger() == player;
        Vec3 arrival =riding ? ArrivalPoints.spaceArrival(starScape,body) : ArrivalPoints.spaceExit(starScape, body);


        if (!ShipTransfer.isReady(targetLevel, arrival)) {
            // dont spam tickets every tick while waiting
            if (player.tickCount % 10 == 0) {
                ShipTransfer.hold(targetLevel, arrival);
            }
            return;
        }


        if (player.getVehicle() instanceof Spaceship ship && ship.getControllingPassenger() == player) {
            ShipTransfer.transfer(player, ship, targetLevel, ArrivalPoints.spaceArrival(starScape, body, ship.getY()), ShipTransfer.spaceAlignment(starScape, body));
            return;
        }


        ShipTransfer.sendPlayer(player, targetLevel, arrival);
    }
    private static ServerLevel resolveLevel(ServerPlayer player, String dimensionId) {
        ResourceLocation dimLocation = ResourceLocation.tryParse(dimensionId);
        if(dimLocation == null) return null;
        return player.getServer().getLevel(ResourceKey.create(Registries.DIMENSION, dimLocation));
    }
}