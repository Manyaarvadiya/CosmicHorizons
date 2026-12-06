package net.distant.cosmos.core.physics.grenade;

import net.distant.cosmos.core.network.physics.BlackholeStatePacket;
import net.distant.cosmos.core.physics.BallConstants;
import net.distant.cosmos.core.physics.BallPhysics;
import net.distant.cosmos.core.physics.BallPhysicsRegistry;
import net.distant.cosmos.core.physics.BounceMotion;
import net.distant.cosmos.core.physics.behavior.ThrownBehavior;
import net.distant.cosmos.core.item.blackhole.BlackholeGrenadeItem;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public final class BlackholeGrenadeBehavior implements ThrownBehavior {

    // whole life of a grenade: thrown -> bounces -> rests -> floats up -> bobs -> collapse animation -> black hole -> gone
    // this class is the first half, CollapseSequence + BlackholeSequence are the second half
    private final Map<Integer, GrenadeFlight> flights = new ConcurrentHashMap<>();
    private final BlackholePull blackholePull = new BlackholePull();
    private final CollapseSequence collapseSequence = new CollapseSequence(blackholePull);

    @Override
    public boolean handles(Item item) {
        return item instanceof BlackholeGrenadeItem;
    }

    @Override
    // bigger ball (double radius) than the steel ball and any old state for that id gets wiped
    public void onJoin(ItemEntity grenadeEntity, BallPhysics physics) {
        physics.radius = BallConstants.RADIUS * 2f;
        forget(grenadeEntity.getId());
    }

    @Override
    public void forget(int grenadeEntityId) {
        flights.remove(grenadeEntityId);
        blackholePull.forget(grenadeEntityId);
        BlackholeField.forget(grenadeEntityId);
    }

    @Override
    public boolean blocksPickup(BallPhysics physics) {
        return physics.grenadePhase == GrenadePhase.BLACKHOLE;
    }

    @Override
    // before floating its just a bouncing ball. floats up when it rested long enough OR after FLOAT_AGE_TICKS so it cant bounce around forever
    public void tick(ItemEntity grenadeEntity, BallPhysics physics, Level currentLevel) {
        GrenadeFlight flight = flights.computeIfAbsent(grenadeEntity.getId(), unseenEntityId -> new GrenadeFlight());

        if (flight.floating) {
            tickFloatingOrCollapse(grenadeEntity, physics, flight);
            return;
        }

        flight.ageTicks++;
        if (flight.ageTicks >= GrenadeSettings.FLOAT_AGE_TICKS){
            startFloating(grenadeEntity, flight);
            tickFloating(grenadeEntity, physics, flight);
            return;
        }

        BounceMotion.tick(grenadeEntity, physics, currentLevel, (restingGrenade, restingPhysics) -> {
            if (restingPhysics.restTicks >= GrenadeSettings.FLOAT_DELAY_TICKS) startFloating(restingGrenade, flight);
        });
    }

    // phase NONE = still floating up, anything else = the collapse sequence is running
    private void tickFloatingOrCollapse(ItemEntity grenadeEntity, BallPhysics physics, GrenadeFlight flight) {
        if (physics.grenadePhase == GrenadePhase.NONE) {
            tickFloating(grenadeEntity, physics, flight);
        }else if (collapseSequence.tick(grenadeEntity, physics)) {
            finish(grenadeEntity);
            return;
        }
        BlackholeStatePacket.send(grenadeEntity, physics);
    }

    private void startFloating(ItemEntity grenadeEntity, GrenadeFlight flight) {
        flight.floating = true;
        flight.bobbing = false;
        flight.bobTicks = 0;
        flight.startY = grenadeEntity.getY();
        grenadeEntity.setNoGravity(true);
        grenadeEntity.setDeltaMovement(Vec3.ZERO);
    }

    // rises at a constant speed until the ceiling, then starts bobbing
    private void tickFloating(ItemEntity grenadeEntity, BallPhysics physics, GrenadeFlight flight){
        grenadeEntity.setNoGravity(true);
        physics.levelOut(GrenadeSettings.FLOAT_LEVEL_BLEND);

        double ceilingY = flight.startY + GrenadeSettings.FLOAT_MAX_RISE;

        if (flight.bobbing){
            bob(grenadeEntity, physics, flight, ceilingY);
        } else if(grenadeEntity.getY() >= ceilingY){
            flight.bobbing = true;
            flight.bobTicks = 0;
            grenadeEntity.setDeltaMovement(Vec3.ZERO);
        } else {
            grenadeEntity.setDeltaMovement(0.0, GrenadeSettings.FLOAT_SPEED, 0.0);
        }
        grenadeEntity.hurtMarked = true;
    }

    // sine wave around the ceiling, after BOB_HOLD_TICKS the collapse starts (EXPANDING)
    private void bob(ItemEntity grenadeEntity, BallPhysics physics, GrenadeFlight flight, double ceilingY) {
        flight.bobTicks++;

        if (flight.bobTicks >= GrenadeSettings.BOB_HOLD_TICKS) {
            grenadeEntity.setDeltaMovement(Vec3.ZERO);
            physics.grenadePhase = GrenadePhase.EXPANDING;
            physics.phaseTicks = 0;
            return;
        }
        double targetY = ceilingY + Math.sin(flight.bobTicks * GrenadeSettings.BOB_SPEED) * GrenadeSettings.BOB_AMPLITUDE;
        grenadeEntity.setDeltaMovement(0.0, targetY - grenadeEntity.getY(), 0.0);
    }

    // all done: remove the entity and every map entry, in that order (discard first)
    private void finish(ItemEntity grenadeEntity) {
        int grenadeEntityId = grenadeEntity.getId();
        grenadeEntity.discard();

        BallPhysicsRegistry.remove(grenadeEntityId);
        forget(grenadeEntityId);
    }
}