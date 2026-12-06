package net.distant.cosmos.api.ship;

import net.distant.cosmos.core.entity.ship.Spaceship;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;

// empty on purpose. if grillo asks why there is no class per ship, its because the ShipBlueprint does all the work (hull, seat, controller, thrust),
// so most addon ships can use this as is: ShipDefinition.builder(modId, "my_ship", BasicSpaceship::new)
public class BasicSpaceship extends Spaceship {

    public BasicSpaceship(EntityType<?> type, Level currentLevel) {
        super(type, currentLevel);
    }
}
