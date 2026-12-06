package net.distant.cosmos.core.physics.behavior;

import net.distant.cosmos.core.physics.charge.BlastChargeBehavior;
import net.distant.cosmos.core.physics.grenade.BlackholeGrenadeBehavior;
import net.distant.cosmos.core.physics.steelball.SteelBallBehavior;
import net.minecraft.world.item.Item;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

public final class ThrownBehaviors {

    // every behavior lives here. first one that handles the item wins, order only matters if two of them handle the same item
    // adding a new throwable only means touching this list, ThrownItemEvents is generic
    private static final List<ThrownBehavior> ALL = new CopyOnWriteArrayList<>(List.of(
            new SteelBallBehavior(),
            new BlastChargeBehavior(),
            new BlackholeGrenadeBehavior()));

    private ThrownBehaviors() {}

    public static void register(ThrownBehavior behavior) {
        if (!ALL.contains(behavior)) ALL.add(behavior);
    }

    public static void unregister(ThrownBehavior behavior) {
        ALL.remove(behavior);
    }


    // null = just a normal item with no custom physics
    public static ThrownBehavior forItem(Item item) {
        for (ThrownBehavior behavior : ALL) {
            if (behavior.handles(item)) return behavior;
        }
        return null;
    }
}
