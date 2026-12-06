package net.distant.cosmos.api.ship.client;

import net.distant.cosmos.api.ship.ShipDefinition;
import net.distant.cosmos.core.client.render.entity.ship.SpaceshipRenderer;
import net.distant.cosmos.core.entity.ship.Spaceship;
import net.minecraft.world.entity.EntityType;
import net.minecraftforge.client.event.EntityRenderersEvent;

// client half of ShipDefinition. call this from your own RegisterRenderers handler, once, and every ship defined through
// ShipDefinition gets its renderer and its look (the look is made here, so it never runs on a dedicated server)
// todo a ship with a weird custom renderer still has to register it by hand, grillo will probably hit that first
public final class ShipClient {

    private ShipClient() {
    }

    public static void registerRenderers(EntityRenderersEvent.RegisterRenderers event) {
        for (ShipDefinition.Registered<?> ship : ShipDefinition.registered()) {
            if (ship.lookFactory() != null) ShipLooks.register(ship.id(), ship.lookFactory().get());

            EntityType<? extends Spaceship> shipType = ship.entityType().get();
            event.registerEntityRenderer(shipType, SpaceshipRenderer::new);
        }
    }
}
