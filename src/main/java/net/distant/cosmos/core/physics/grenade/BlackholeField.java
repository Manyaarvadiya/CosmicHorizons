package net.distant.cosmos.core.physics.grenade;

import net.distant.cosmos.core.physics.BallPhysics;
import net.minecraft.world.entity.item.ItemEntity;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

final class BlackholeField {

    private static final double MIN_DRIFT_FACTOR = 0.25;

    // everything one black hole needs for merging. maxScale is where it is growing toward, targetScale goes up when it eats another hole
    // consumed / master = this one got swallowed by that one
    static final class Hole {

        final int grenadeEntityId;
        ItemEntity entity;
        BallPhysics physics;
        float maxScale = GrenadeSettings.BLACKHOLE_MAX_SCALE;
        float targetScale = GrenadeSettings.BLACKHOLE_MAX_SCALE;
        int extraHoldTicks;
        int swallowedCount;
        boolean consumed;
        int consumedTicks;
        float consumedScale;
        Hole master;
        boolean drifting;
        double driftX;
        double driftY;
        double driftZ;

        Hole(int grenadeEntityId) {
            this.grenadeEntityId = grenadeEntityId;
        }
    }

    // all active holes by entity id, shared so they can see each other
    private static final Map<Integer, Hole> holes = new ConcurrentHashMap<>();

    private BlackholeField() {}

    static Hole enter(ItemEntity grenadeEntity, BallPhysics physics) {
        Hole hole = holes.computeIfAbsent(grenadeEntity.getId(), Hole::new);
        hole.entity = grenadeEntity;
        hole.physics = physics;
        return hole;
    }

    static boolean contains(int grenadeEntityId) {
        return holes.containsKey(grenadeEntityId);
    }

    static void forget(int grenadeEntityId) {
        holes.remove(grenadeEntityId);
    }

    // size multiplier from the scale, 1 for a normal hole, more after merges
    static float size(Hole hole) {
        return Math.max(1f, hole.maxScale / GrenadeSettings.BLACKHOLE_MAX_SCALE);
    }

    // the swallowed hole shrinks and gives part of its lost scale (MERGE_ABSORB) to the master, capped at 2.75x
    static void feed(Hole master, float lost) {
        float maxTargetScale = GrenadeSettings.BLACKHOLE_MAX_SCALE * GrenadeSettings.MERGE_MAX_GROWTH;
        master.targetScale = Math.min(maxTargetScale, master.targetScale + lost * GrenadeSettings.MERGE_ABSORB);
    }

    static void settle(Hole hole) {
        hole.maxScale += (hole.targetScale - hole.maxScale) * GrenadeSettings.MERGE_GROWTH_BLEND;
    }

    // for every other hole that this one outweighs: inside the pull range it drifts toward this one, inside the swallow range it gets eaten
    static void interact(Hole thisHole) {
        ItemEntity grenadeEntity = thisHole.entity;
        double visualRad = BlackholeRadius.visual(thisHole.physics.blackholeScale);
        double pullRange = visualRad * GrenadeSettings.MERGE_PULL_RANGE;
        double pullRangeSq = pullRange * pullRange;
        double swallowRange = visualRad * GrenadeSettings.MERGE_SWALLOW_FRACTION;
        double swallowRangeSq = swallowRange*swallowRange;

        for (Hole other : holes.values()) {
            if (other == thisHole || other.consumed) continue;

            if (other.entity.isRemoved()) {
                holes.remove(other.grenadeEntityId);
                continue;
            }


            if (other.physics.blackholeScale < GrenadeSettings.MERGE_MIN_SCALE) continue;
            if (other.entity.level() != grenadeEntity.level() || !outweighs(thisHole, other)) continue;

            double deltaX = grenadeEntity.getX() - other.entity.getX();
            double deltaY = grenadeEntity.getY() - other.entity.getY();
            double deltaZ = grenadeEntity.getZ() - other.entity.getZ();
            double distanceSqToOther = deltaX * deltaX + deltaY * deltaY + deltaZ * deltaZ;
            if(distanceSqToOther > pullRangeSq) continue;
            if (distanceSqToOther <= swallowRangeSq){
                swallow(thisHole, other);
            }else{
                drift(other, deltaX, deltaY, deltaZ, Math.sqrt(distanceSqToOther), pullRange);
            }
        }
    }

    // bigger scale wins, on a tie the lower id wins so both dont eat each other
    private static boolean outweighs(Hole thisHole, Hole other) {
        float mine = thisHole.physics.blackholeScale;
        float theirs = other.physics.blackholeScale;
        return mine > theirs || (mine == theirs && thisHole.grenadeEntityId < other.grenadeEntityId);
    }

    private static void drift(Hole other, double deltaX, double deltaY, double deltaZ, double distance, double range) {
        double driftFactor = Math.max(MIN_DRIFT_FACTOR,1.0 - distance / range);
        double driftStep = GrenadeSettings.MERGE_DRIFT_SPEED*driftFactor / distance;

        other.driftX = deltaX * driftStep;
        other.driftY = deltaY*driftStep;
        other.driftZ = deltaZ * driftStep;
        other.drifting = true;
    }

    // marks the other as consumed, extends the masters hold time so the merge looks longer
    private static void swallow(Hole thisHole, Hole other) {
        other.consumed = true;
        other.consumedTicks = 0;
        other.consumedScale = other.physics.blackholeScale;
        other.master = thisHole;

        thisHole.swallowedCount += 1 + other.swallowedCount;
        thisHole.extraHoldTicks += GrenadeSettings.MERGE_EXTRA_HOLD_TICKS;
    }
}