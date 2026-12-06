package net.distant.cosmos.core.physics.grenade;

import net.distant.cosmos.core.physics.BallPhysics;
import net.distant.cosmos.core.physics.Easing;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.item.ItemEntity;
final class BlackholeSequence {

    // timeline in ticks: grow -> hold -> shrink -> drain. merges add extra hold time (hole.extraHoldTicks)
    private static final int GROW_END = GrenadeSettings.BLACKHOLE_GROW_TICKS;
    private static final int BASE_HOLD_END = GROW_END + GrenadeSettings.BLACKHOLE_HOLD_TICKS;
    private static final double SPIN_FALLOFF = 1.5;

    private final BlackholePull blackholePull;

    BlackholeSequence(BlackholePull pull) {
        this.blackholePull = pull;
    }

    // one tick of the black hole. returns true when its completely done
    boolean tick(ItemEntity grenadeEntity, BallPhysics physics) {
        BlackholeField.Hole hole = BlackholeField.enter(grenadeEntity, physics);
        physics.prevBlackholeScale = physics.blackholeScale;
        // got swallowed by a bigger hole: run the shrinking death animation insted of the normal timeline
        if (hole.consumed) return consumed(grenadeEntity, physics, hole);

        // a bigger hole is pulling this one closer, apply its drift for this tick and clear the flag
        if (hole.drifting) {
            grenadeEntity.setDeltaMovement(hole.driftX, hole.driftY, hole.driftZ);
            hole.drifting = false;
        }

        int ticks = physics.phaseTicks;
        int holdEnd = BASE_HOLD_END + hole.extraHoldTicks;
        int shrinkEnd = holdEnd + GrenadeSettings.BLACKHOLE_SHRINK_TICKS;
        int drainEnd = shrinkEnd + GrenadeSettings.DRAIN_TICKS;


        // merge logic only runs during grow / hold
        if(ticks <= holdEnd) {
            BlackholeField.settle(hole);
            BlackholeField.interact(hole);
        }

        if (ticks <= GROW_END) {
            grow(grenadeEntity, physics, hole, ticks);
        } else if (ticks <= holdEnd) {
            hold(grenadeEntity, physics, hole);
        } else if (ticks <= shrinkEnd) {
            shrink(grenadeEntity, physics, hole, ticks, holdEnd);
        } else {
            return drain(grenadeEntity, physics, ticks, drainEnd);
        }
        physics.spinYaw(spinSpeed(physics.blackholeScale, hole.maxScale));
        return false;
    }
    // spins slow when big, fast when its shrinking (pow falloff 1.5)
    private static float spinSpeed(float scale, float maxScale) {
        float shrinkFactor = 1f - Mth.clamp(scale / maxScale, 0f, 1f);
        float spinRange = GrenadeSettings.SPIN_FAST_SPEED - GrenadeSettings.BLACKHOLE_SLOW_SPIN;
        return GrenadeSettings.BLACKHOLE_SLOW_SPIN + spinRange * (float) Math.pow(shrinkFactor, SPIN_FALLOFF);
    }

    // scale follows PanoramaEngine.smootherstep, pull strength is the progress
    private void grow(ItemEntity grenadeEntity, BallPhysics physics, BlackholeField.Hole hole, int ticks) {
        float progress = ticks / (float) GROW_END;
        physics.blackholeScale = hole.maxScale * Easing.smootherrrstep(progress);
        blackholePull.pull(grenadeEntity, progress, physics.blackholeScale, BlackholeField.size(hole));
    }


    private void hold(ItemEntity grenadeEntity, BallPhysics physics, BlackholeField.Hole hole) {
        physics.blackholeScale = hole.maxScale;
        blackholePull.pull(grenadeEntity, 1f, physics.blackholeScale, BlackholeField.size(hole));
    }

    private void shrink(ItemEntity grenadeEntity,BallPhysics physics, BlackholeField.Hole hole, int ticks, int holdEnd) {
        float eased = Easing.smootherrrstep((ticks - holdEnd) / (float) GrenadeSettings.BLACKHOLE_SHRINK_TICKS);
        physics.blackholeScale = hole.maxScale * (1f-eased);
        // finale happens once, a tick after the shrink starts
        if (ticks == holdEnd + GrenadeSettings.FINALE_DELAY_TICKS) blackholePull.finale(grenadeEntity);
        blackholePull.ebb(grenadeEntity, 1f - eased, physics.blackholeScale, BlackholeField.size(hole));
    }

    // done when the time is up or no blocks are flying anymore
    private boolean drain(ItemEntity grenadeEntity, BallPhysics physics, int ticks, int drainEnd) {
        blackholePull.drain(grenadeEntity, physics.blackholeScale);
        return ticks > drainEnd || blackholePull.isDrained(grenadeEntity);
    }

    // dying hole: scale goes to 0 over MERGE_DOOM_TICKS, what it loses is fed to the master, and it gets dragged toward it
    private boolean consumed(ItemEntity dyingGrenade, BallPhysics physics, BlackholeField.Hole hole) {
        hole.consumedTicks++;
        float progress = Mth.clamp(hole.consumedTicks / (float) GrenadeSettings.MERGE_DOOM_TICKS, 0f, 1f);
        physics.blackholeScale = hole.consumedScale * (1f - Easing.smootherrrstep(progress));

        BlackholeField.Hole master = hole.master;
        if (master != null && !master.entity.isRemoved()) {
            float lost = physics.prevBlackholeScale - physics.blackholeScale;
            BlackholeField.feed(master, lost);

            dyingGrenade.setDeltaMovement(
                    (master.entity.getX() - dyingGrenade.getX())*GrenadeSettings.MERGE_DOOM_PULL,
                    (master.entity.getY() - dyingGrenade.getY()) * GrenadeSettings.MERGE_DOOM_PULL,
                    (master.entity.getZ() - dyingGrenade.getZ()) * GrenadeSettings.MERGE_DOOM_PULL);
        }

        blackholePull.drain(dyingGrenade, physics.blackholeScale);
        physics.spinYaw(spinSpeed(physics.blackholeScale, hole.maxScale));
        return hole.consumedTicks >= GrenadeSettings.MERGE_DOOM_TICKS;
    }
}