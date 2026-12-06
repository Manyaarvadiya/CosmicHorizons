package net.distant.cosmos.core.physics.grenade;

import net.distant.cosmos.core.physics.BallPhysics;
import net.distant.cosmos.core.physics.Easing;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.phys.Vec3;

final class CollapseSequence {

    private final BlackholeSequence blackholeSequence;

    CollapseSequence(BlackholePull pull){
        this.blackholeSequence = new BlackholeSequence(pull);
    }

    // runs while the grenade is in one of the collapse phases. returns true when the whole thign is finished
    // no gravity, no motion. in the BLACKHOLE phase it also cant be picked up
    boolean tick(ItemEntity entity, BallPhysics physics) {
        entity.setNoGravity(true);
        entity.setDeltaMovement(Vec3.ZERO);


        if (physics.grenadePhase == GrenadePhase.BLACKHOLE) {
            entity.setNeverPickUp();
            entity.setPickUpDelay(Integer.MAX_VALUE);
        }

        physics.phaseTicks++;

        boolean finished = false;
        switch (physics.grenadePhase) {
            case EXPANDING -> expand(physics);
            case SPINNING -> spin(physics);
            case SHRINKING -> shrink(physics);
            case BLACKHOLE -> finished = blackholeSequence.tick(entity, physics);
            default -> {}
        }

        entity.hurtMarked = true;
        return finished;
    }

    // expanding: just levels the ball out, then moves on to spinning
    private void expand(BallPhysics physics) {
        physics.levelOut(GrenadeSettings.EXPAND_LEVEL_BLEND);
        if (physics.phaseTicks < GrenadeSettings.EXPAND_TICKS) return;

        physics.levelOut(1f);
        physics.grenadePhase = GrenadePhase.SPINNING;
        physics.phaseTicks = 0;
    }

    // spinning: yaw speed ramps up with the PanoramaEngine.smoother step
    private void spin(BallPhysics physics) {
        float progress = physics.phaseTicks / (float) GrenadeSettings.SPIN_TICKS;
        physics.spinYaw(GrenadeSettings.SPIN_CRUISE_SPEED*Easing.smootherrrstep(progress));

        if (physics.phaseTicks >= GrenadeSettings.SPIN_TICKS) {
            physics.grenadePhase = GrenadePhase.SHRINKING;
            physics.phaseTicks = 0;
        }
    }

    // shrinking: spin goes from cruise to fast, then it turns into the black hole at scale 0
    private void shrink(BallPhysics physics){
        float progress = Easing.easeOut(physics.phaseTicks / (float) GrenadeSettings.SHRINK_TICKS);
        float range = GrenadeSettings.SPIN_FAST_SPEED - GrenadeSettings.SPIN_CRUISE_SPEED;
        physics.spinYaw(GrenadeSettings.SPIN_CRUISE_SPEED + range * progress);

        if (physics.phaseTicks >= GrenadeSettings.SHRINK_TICKS) {
            physics.grenadePhase = GrenadePhase.BLACKHOLE;
            physics.phaseTicks = 0;
            physics.blackholeScale = 0f;
            physics.prevBlackholeScale=0f;
        }
    }
}