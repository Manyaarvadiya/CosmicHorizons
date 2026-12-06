package net.distant.cosmos.core.physics.steelball;

import net.distant.cosmos.core.physics.BallPhysics;
import net.distant.cosmos.core.physics.BounceMotion;
import net.distant.cosmos.core.physics.behavior.ThrownBehavior;
import net.distant.cosmos.core.item.steelball.SteelBallItem;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;

public final class SteelBallBehavior implements ThrownBehavior {

    @Override
    public boolean handles(Item item) {
        return item instanceof SteelBallItem;
    }

    @Override
    // steel ball = plain bouncing, nothing else on top
    public void tick(ItemEntity thrownBall,BallPhysics ballPhysics, Level currentLevel) {
        BounceMotion.tick(thrownBall,ballPhysics, currentLevel);
    }
}
