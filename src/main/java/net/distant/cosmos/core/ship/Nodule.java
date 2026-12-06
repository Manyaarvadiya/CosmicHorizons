package net.distant.cosmos.core.ship;

import net.distant.cosmos.core.entity.ship.Spaceship;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;

// the steel ship. hull, seat and look are described in SteelShip, this is only the entity class
public class Nodule extends Spaceship {

    public Nodule(EntityType<?> type, Level currentLevel){
        super(type,currentLevel);
    }

//    @Override
//    public ResourceLocation getModelLocation() {
//        // model location is empty, renderer must not use this.
//        return new ResourceLocation("");
//    }
}
