package net.distant.cosmos.core.physics.charge;

import net.distant.cosmos.core.physics.BallPhysics;
import net.distant.cosmos.core.physics.BallPhysicsRegistry;
import net.distant.cosmos.core.physics.ContactProbe;
import net.distant.cosmos.core.physics.EntitySync;
import net.distant.cosmos.core.physics.PhysicsSounds;
import net.distant.cosmos.core.physics.behavior.ThrownBehavior;
import net.distant.cosmos.core.item.blastcharge.BlastChargeItem;
import net.distant.cosmos.core.network.physics.BallRotationPacket;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

public final class BlastChargeBehavior implements ThrownBehavior {

    private static final int SUPPORT_CHECK_INTERVAL = 4;
    private static final double GROUND_BIAS = 0.01;
    private static final double PIN_TOLERANCE_SQ = 1e-10;

    private final ChargeFuse chargeFuse = new ChargeFuse();
    private final StuckCharges stuckCharges = new StuckCharges();
    private final ChainReaction chainReaction = new ChainReaction(chargeFuse);

    @Override
    public boolean handles(Item item) {
        return item instanceof BlastChargeItem;
    }

    @Override
    // 3 states: stuck to something (hold it there), no gravity but not stuck (try to reattach, e.g. after a reload), or still flying (stick as soon as it touches something)
    // the fuse runs on top of all that once its armed
    public void tick(ItemEntity chargeEntity, BallPhysics physics, Level currentLevel) {
        int blastChargeEntityId = chargeEntity.getId();

        if (stuckCharges.isStuck(blastChargeEntityId)) {
            holdAnchor(chargeEntity, physics, currentLevel);
        } else if (chargeEntity.isNoGravity()) {
            reattach(chargeEntity, physics, currentLevel);
        } else {
            flyOrStick(chargeEntity, physics, currentLevel);
        }

        if(chargeFuse.isArmed(blastChargeEntityId) && chargeFuse.advance(blastChargeEntityId)) detonate(chargeEntity, currentLevel);
    }

    @Override
    public void forget(int blastChargeEntityId) {
        chargeFuse.clear(blastChargeEntityId);
        stuckCharges.release(blastChargeEntityId);
    }

    // in contact with any block = stick to the best face. otherwise keep rolling like a normal ball
    private void flyOrStick(ItemEntity chargeEntity, BallPhysics physics, Level currentLevel) {
        if (isInContact(chargeEntity)) {
            int contactMask = ContactProbe.touching(currentLevel, chargeEntity);
            if (contactMask != 0){
                stickTo(chargeEntity, physics, currentLevel, pickFace(contactMask, physics, chargeEntity.onGround()), true);
                return;
            }
        }

        Vec3 velocity = chargeEntity.getDeltaMovement();
        physics.remember(velocity.x, velocity.y, velocity.z);
        physics.restTicks = 0;
        physics.tickRotation(false, velocity.x, velocity.z);
    }

    private void reattach(ItemEntity chargeEntity, BallPhysics physics, Level currentLevel) {
        int contactMask = ContactProbe.touching(currentLevel, chargeEntity);
        if (contactMask == 0){
            chargeEntity.setNoGravity(false);
            return;
        }

        stickTo(chargeEntity,physics, currentLevel, pickFace(contactMask, physics, chargeEntity.onGround()), false);
    }

    private boolean isInContact(ItemEntity chargeEntity) {
        return chargeEntity.onGround() || chargeEntity.horizontalCollision || chargeEntity.verticalCollision;
    }

    // picks the face it was moving into the hardest: dot of last tick velocity with each touching direction. ground gets a tiny bias so resting charges pick DOWN
    private SurfaceFace pickFace(int contactMask, BallPhysics physics, boolean onGround) {
        SurfaceFace bestFace = SurfaceFace.DOWN;
        double bestScore = -Double.MAX_VALUE;

        for (Direction direction : Direction.values()) {
            if (!ContactProbe.has(contactMask, direction)) continue;

            double score = physics.lastVx * direction.getStepX()
                    + physics.lastVy * direction.getStepY()
                    + physics.lastVz * direction.getStepZ();
            if (direction == Direction.DOWN && onGround) score += GROUND_BIAS;

            if(score > bestScore) {
                bestScore = score;
                bestFace = SurfaceFace.of(direction);
            }
        }

        return bestFace;
    }

    // freezes everything: no gravity, no speed, orientation from the face, remembers the anchor position, arms the fuse, then syncs to clients
    // shouldPlayStickSound = play the sound (not when just reattaching)
    private void stickTo(ItemEntity chargeEntity, BallPhysics physics, Level currentLevel, SurfaceFace face, boolean shouldPlayStickSound) {
        int blastChargeEntityId = chargeEntity.getId();

        chargeEntity.setDeltaMovement(Vec3.ZERO);
        chargeEntity.setNoGravity(true);

        StickOrientation.apply(physics, face);
        physics.freezeRotation();
        physics.forgetVelocity();

        stuckCharges.attach(blastChargeEntityId, face, chargeEntity.position());
        chargeFuse.arm(blastChargeEntityId);
        EntitySync.push(chargeEntity);
        BallRotationPacket.send(chargeEntity, physics);

        if(shouldPlayStickSound) PhysicsSounds.stick(currentLevel, chargeEntity);
    }

    // keeps it pinned. only every 4 ticks (offset by id so they dont all check on the same tick) it checks the block it is stuck to still exists, if not it falls
    private void holdAnchor(ItemEntity chargeEntity, BallPhysics physics, Level currentLevel) {
        StuckCharges.Anchor anchor = stuckCharges.anchorOf(chargeEntity.getId());
        if (anchor == null) return;

        pin(chargeEntity, anchor);

        if ((chargeEntity.tickCount + chargeEntity.getId()) % SUPPORT_CHECK_INTERVAL != 0) return;
        BallRotationPacket.send(chargeEntity, physics);

        if (!ContactProbe.touches(currentLevel, chargeEntity, anchor.face().supportDirection())) {
            unstick(chargeEntity);
        }
    }

    private void pin(ItemEntity chargeEntity, StuckCharges.Anchor anchor) {
        chargeEntity.setNoGravity(true);
        chargeEntity.setDeltaMovement(Vec3.ZERO);

        if (chargeEntity.position().distanceToSqr(anchor.worldX(), anchor.worldY(), anchor.worldZ()) > PIN_TOLERANCE_SQ) {
            chargeEntity.setPos(anchor.worldX(), anchor.worldY(), anchor.worldZ());
        }
    }

    private void unstick(ItemEntity chargeEntity) {
        int blastChargeEntityId = chargeEntity.getId();
        stuckCharges.release(blastChargeEntityId);
        chargeEntity.setNoGravity(false);
        chargeEntity.setDeltaMovement(Vec3.ZERO);
        EntitySync.push(chargeEntity);

        BallPhysics registeredPhysics = BallPhysicsRegistry.get(blastChargeEntityId);
        if (registeredPhysics != null) {
            registeredPhysics.restTicks = 0;
            registeredPhysics.forgetVelocity();
        }
    }

    // explode, remove everything, then tell the neighbours (chain reaction). posistion is saved before discard()
    private void detonate(ItemEntity chargeEntity, Level currentLevel) {
        int blastChargeEntityId = chargeEntity.getId();
        double blastX = chargeEntity.getX();
        double blastY = chargeEntity.getY();
        double blastZ = chargeEntity.getZ();

        ChargeBlast.detonate(currentLevel, blastX, blastY, blastZ);
        chargeEntity.discard();


        BallPhysicsRegistry.remove(blastChargeEntityId);
        forget(blastChargeEntityId);

        chainReaction.trigger(currentLevel, chargeEntity, blastX, blastY, blastZ);
    }
}