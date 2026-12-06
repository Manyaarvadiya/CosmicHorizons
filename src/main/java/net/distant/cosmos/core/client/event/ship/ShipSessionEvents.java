package net.distant.cosmos.core.client.event.ship;

import net.distant.cosmos.CosmosMod;
import net.distant.cosmos.core.client.camera.CameraBlend;
import net.distant.cosmos.core.client.render.ship.ShipAnimation;
import net.distant.cosmos.core.client.render.ship.ShipEffects;
import net.distant.cosmos.core.client.render.ship.ShipReentry;
import net.distant.cosmos.core.ship.ShipFlightMemory;
import net.distant.cosmos.core.client.camera.ShipCameraLag;
import net.distant.cosmos.core.client.input.ship.SpaceShipInputState;
import net.distant.cosmos.core.ship.transfer.ShipHandoff;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = CosmosMod.MODID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
public final class ShipSessionEvents {

    private ShipSessionEvents(){
    }

    @SubscribeEvent
    public static void loggedOut(ClientPlayerNetworkEvent.LoggingOut event) {
        ShipFlightMemory.clear();
        ShipHandoff.reset();
        ShipEffects.clear();
        ShipReentry.clear();
        ShipAnimation.clear();
        ShipCameraLag.reset();
        CameraBlend.reset();
        SpaceShipInputState.reset();
    }
}
