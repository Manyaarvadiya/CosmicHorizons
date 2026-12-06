package net.distant.cosmos.core.physics.behavior;

import net.distant.cosmos.core.physics.BallPhysics;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;

public interface ThrownBehavior {

    // one of these per throwable kind. ThrownBehaviors picks the right one by item
    // handles = does this behavior own that item
    boolean handles(Item item);

    // runs every server tick for every thrown item of this kind (see ThrownItemEvents.onLevelTick)
    void tick(ItemEntity thrownItem,BallPhysics ballPhysics, Level currentLevel);

    // optional hooks, only override what you need
    // onJoin = the item entity just got added to the level
    default void onJoin(ItemEntity thrownItem,BallPhysics ballPhysics) {}

    // cleanup when the entity is gone, drop any maps keyed by its id or they leak
    default void forget(int itemEntityId) {}

    // true = player cant pick it up right now (the grenade does this while its a black hole)
    default boolean blocksPickup(BallPhysics physics) {
        return false;
    }
}
