package net.distant.cosmos.core.entity.ship;

import net.distant.cosmos.core.ship.controller.SpaceshipController;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

final class ShipFlightPublisher {

    private static final double VELOCITY_PUBLISH_SQR = 1.0E-4D;
    private static final float LEVEL_EPSILON = 0.001F;
    private static final float THROTTLE_EPSILON = 0.01F;

    private final EntityDataAccessor<Float> throttle;
    private final EntityDataAccessor<Float> reverse;
    private final EntityDataAccessor<Float> superLevel;
    private final EntityDataAccessor<Float> landing;
    private final EntityDataAccessor<Vector3f> velocity;

    ShipFlightPublisher(EntityDataAccessor<Float> throttle,
                        EntityDataAccessor<Float> reverse,
                        EntityDataAccessor<Float> superLevel,
                        EntityDataAccessor<Float> landing,
                        EntityDataAccessor<Vector3f> velocity){
        this.throttle = throttle;
        this.reverse = reverse;
        this.superLevel = superLevel;
        this.landing = landing;
        this.velocity=velocity;
    }

    void publish(SynchedEntityData shipSyncedData, SpaceshipController controller, Vec3 motion) {
        publishThrottle(shipSyncedData, (float) controller.getThrottleLevel());
        publishLevel(shipSyncedData, reverse, controller.getReverseLevel());
        publishLevel(shipSyncedData, superLevel, controller.getSuperLevel());
        publishLevel(shipSyncedData, landing, controller.getLandingLevel());
        publishVelocity(shipSyncedData, motion);
    }

    private void publishThrottle(SynchedEntityData shipSyncedData, float now) {
        float published = shipSyncedData.get(throttle);
        // always push a zero out, the 0.01 threshold would leave a tiny throttle stuck on other clients
        boolean settled = now == 0.0F && published != 0.0F;

        if (settled || Math.abs(now - published) > THROTTLE_EPSILON) {
            shipSyncedData.set(throttle, now);
        }
    }

    private void publishLevel(SynchedEntityData shipSyncedData, EntityDataAccessor<Float> accessor, float now) {
        if (Math.abs(now - shipSyncedData.get(accessor)) > LEVEL_EPSILON) {
            shipSyncedData.set(accessor, now);
        }
    }

    private void publishVelocity(SynchedEntityData shipSyncedData, Vec3 motion) {
        Vector3f published = shipSyncedData.get(velocity);
        double deltaX = motion.x - published.x;
        double deltaY = motion.y - published.y;
        double deltaZ = motion.z - published.z;


        if (deltaX * deltaX + deltaY*deltaY + deltaZ*deltaZ > VELOCITY_PUBLISH_SQR) {
            shipSyncedData.set(velocity, new Vector3f((float) motion.x, (float) motion.y, (float) motion.z));
        }
    }
}
