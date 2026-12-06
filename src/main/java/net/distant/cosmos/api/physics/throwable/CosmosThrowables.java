package net.distant.cosmos.api.physics.throwable;

import net.distant.cosmos.core.physics.BallPhysics;
import net.distant.cosmos.core.physics.BounceMotion;
import net.distant.cosmos.core.physics.behavior.ThrownBehavior;
import net.distant.cosmos.core.physics.behavior.ThrownBehaviors;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;

import java.util.function.Predicate;


public final class CosmosThrowables {

    @FunctionalInterface
    public interface Tick {
        void run(ItemEntity thrownItem, BallPhysics ballPhysics, Level currentLevel);
    }

    private CosmosThrowables() {}

    public static ThrownBehavior bouncy(Item... items) {
        return add(of(candidateItem -> contains(items, candidateItem), BounceMotion::tick));
    }

    public static ThrownBehavior bouncy(Predicate<Item> match) {
        return add(of(match, BounceMotion::tick));
    }

    public static ThrownBehavior custom(Predicate<Item> match, Tick tick) {
        return add(of(match, tick));
    }

    public static ThrownBehavior custom(Item item, Tick tick) {
        return add(of(candidateItem -> candidateItem == item, tick));
    }

    public static ThrownBehavior bouncyThen(Predicate<Item> match, Tick after) {
        return add(of(match, (thrownItem, ballPhysics, currentLevel) -> {
            BounceMotion.tick(thrownItem, ballPhysics, currentLevel);
            after.run(thrownItem, ballPhysics, currentLevel);
        }));
    }

    public static void remove(ThrownBehavior behavior) {
        ThrownBehaviors.unregister(behavior);
    }

    private static boolean contains(Item[] pool, Item item) {
        for(Item entry : pool) if(entry == item) return true;
        return false;
    }

    private static ThrownBehavior add(ThrownBehavior behavior) {
        ThrownBehaviors.register(behavior);
        return behavior;
    }

    private static ThrownBehavior of(Predicate<Item> match, Tick tickAction) {
        return new ThrownBehavior(){
            @Override
            public boolean handles(Item item) {
                return match.test(item);
            }

            @Override
            public void tick(ItemEntity thrownItem, BallPhysics ballPhysics, Level currentLevel) {
                tickAction.run(thrownItem, ballPhysics, currentLevel);
            }
        };
    }
}
