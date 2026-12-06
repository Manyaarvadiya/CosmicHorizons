package net.distant.cosmos.core.client.camera;

import net.distant.cosmos.CosmosMod;
import net.distant.cosmos.core.entity.ship.Spaceship;
import net.distant.cosmos.core.ship.SpaceshipRider;
import net.distant.cosmos.core.ship.transfer.ShipHandoff;
import net.minecraft.client.Minecraft;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ViewportEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = CosmosMod.MODID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
public final class ShipCameraEvents {

    private ShipCameraEvents(){
    }

    @SubscribeEvent
    public static void renderTick(TickEvent.RenderTickEvent event){
        if (event.phase != TickEvent.Phase.START) return;

        Minecraft minecraft = Minecraft.getInstance();
        Spaceship spaceship = minecraft.player == null ? null : SpaceshipRider.shipOf(minecraft.player);

        if (spaceship == null) {
            boolean waiting = minecraft.player != null && minecraft.player.getVehicle() == null && ShipHandoff.isHolding();
            if (!waiting) {
                ShipCameraLag.clear();
                ShipCameraLag.release(minecraft.getDeltaFrameTime());
            }

            return;
        }
        ShipCameraLag.update(spaceship, event.renderTickTime, minecraft.getDeltaFrameTime());
    }


    @SubscribeEvent
    public static void computeFov(ViewportEvent.ComputeFov event) {
        float extra = ShipCameraLag.fovBoost();

        if (!event.usedConfiguredFov() || extra == 0.0F) return;

        event.setFOV(event.getFOV() + extra);
    }
}
