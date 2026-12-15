package net.distant.cosmos.core.ship;

import net.distant.cosmos.CosmosMod;
import net.distant.cosmos.api.ship.ShipBlueprint;
import net.distant.cosmos.api.ship.ShipDefinition;
import net.distant.cosmos.core.client.render.entity.ship.SteelShipLook;
import net.distant.cosmos.core.ship.controller.AdvancedController;
import net.distant.cosmos.core.registry.CosmosEntities;
import net.distant.cosmos.core.registry.CosmosItems;
import net.distant.cosmos.Configuration;
import net.minecraft.world.item.Item;

// our own ship, written the way an addon would write theirs. it is the example for ShipDefinition
public final class SteelShip {

    // numbers are model editor units, the scale is applied by the blueprint. landed hull is taller, gear is out
    public static final ShipDefinition.Registered<Nodule> STEEL = ShipDefinition
            .builder(CosmosMod.MODID, "space_ship", Nodule::new)
            .size(1, 2)
            .blueprint(ShipBlueprint.builder()
                    .modelScale(1.25F)
                    .hullBox(0.0F, 0.90625F, 0.0F, 0.625F, 0.71875F, 0.75F)
                    .hullBox(-1.03125F, 0.5F, 0.0F, 0.40625F, 0.5F, 1.5F)
                    .hullBox(1.03125F, 0.5F, 0.0F, 0.40625F, 0.5F, 1.5F)
                    .landedHullBox(0.0F, 1.19F, 0.0F, 0.625F, 0.97F, 0.6F)
                    .landedHullBox(-1.03125F, 1.19F, 0.0F, 0.40625F, 1.19F, 0.5F)
                    .landedHullBox(1.03125F, 1.19F, 0.0F, 0.40625F, 1.19F, 0.5F)
                    .seat(0.0F, 0.03F, 0.2F)
                    .exit(0.0F, 2.4F, 0.2F)
                    .thrust(0.055D, Configuration.steelShipSpeed)
                    .controller(AdvancedController::new))
            .look(SteelShipLook::create)
            // hull is almost 4 blocks long, so it cant spawn on top of the player
            .item("steel_ship", new Item.Properties().stacksTo(1), 3.2)
            .register(CosmosEntities.ENTITIES, CosmosItems.ITEMS);

    private SteelShip() {
    }

    // touching the class is what registers the ship, the mod constructor calls this before the registries are added to the bus
    public static void init() {
    }
}
