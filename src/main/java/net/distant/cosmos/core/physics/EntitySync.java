package net.distant.cosmos.core.physics;

import net.minecraft.world.entity.Entity;

public final class EntitySync {

    private EntitySync() {}

    // hurtMarked makes the server send the new velocity to the clients, without it they keep predicting the old motion and the ball looks laggy
    // hasImpulse is the same kind of flag, just set both
    public static void push(Entity entity){
        entity.hurtMarked  = true;
        entity.hasImpulse = true;
    }
}