package net.distant.cosmos.core.universe;

import net.distant.cosmos.api.universe.Cosmos;
import net.distant.cosmos.api.universe.data.StarScape;
import net.distant.cosmos.api.universe.data.object.Planet;
import net.distant.cosmos.core.network.CosmosNetworkHandler;
import net.distant.cosmos.core.entity.ship.Spaceship;
import net.distant.cosmos.core.network.universe.TeleportRequestPacket;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.joml.Vector3f;

@Mod.EventBusSubscriber(modid = "cosmos", bus = Mod.EventBusSubscriber.Bus.FORGE, value = {Dist.CLIENT})
public class CosmosEntryHandler {


    // what we already asked for, so we dont spam the server every tick
    private static String requestedDimension;

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event){
        if(event.phase != TickEvent.Phase.END) return;

        LocalPlayer player = Minecraft.getInstance().player;
        if (player == null || CosmosNetworkHandler.INSTANCE == null || player.getVehicle() instanceof Spaceship){
            requestedDimension = null;
            return;
        }
        String dimensionId= player.level().dimension().location().toString();
        StarScape starScape = Cosmos.findStarScapeByDimension(dimensionId);
        if (starScape == null || !dimensionId.equals(starScape.dimensionId)) {
            requestedDimension  = null;
            return;
        }

        Vector3f playerPos = player.position().toVector3f();
        // true = use the collision hook
        Planet target = PlanetEntry.find(starScape, playerPos, true);
        if(target == null) {
            requestedDimension = null;
            return;
        }
        // ships dont come through here, they use the landing packet
        if (target.dimensionId.equals(requestedDimension)) return;

        requestedDimension = target.dimensionId;
        CosmosNetworkHandler.INSTANCE.sendToServer(new TeleportRequestPacket(target.dimensionId));
    }


    public static void reset() {
        requestedDimension = null;
    }
}
