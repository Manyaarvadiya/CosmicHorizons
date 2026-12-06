package net.distant.cosmos.core.client.input.ship;

import net.distant.cosmos.core.entity.ship.Spaceship;
import net.distant.cosmos.core.ship.controller.SpaceshipController;
import net.minecraftforge.eventbus.api.Event;

public class ModifySpaceShipInputEvent extends Event {
    private final Spaceship spaceship;
    private final SpaceshipController controller;

    public ModifySpaceShipInputEvent(Spaceship spaceship, SpaceshipController controller) {
        this.spaceship = spaceship;
        this.controller = controller;
    }

    public Spaceship getSpaceship() {
        return spaceship;
    }

    public SpaceshipController getController() {
        return controller;
    }
}
