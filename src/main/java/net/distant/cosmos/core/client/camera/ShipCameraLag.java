package net.distant.cosmos.core.client.camera;

import net.distant.cosmos.core.client.render.ship.ShipEffects;
import net.distant.cosmos.core.entity.ship.Spaceship;
import net.distant.cosmos.core.ship.controller.SpaceshipController;
import net.distant.cosmos.core.ship.transfer.ShipHandoff;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.UUID;

// camera for ship flight. lags behind the ship rotation, fov widens with thrust / boost / kicks / turns
public final class ShipCameraLag {

    // camera feel. *_FOLLOW is how fast the lag catches up (per frame fraction), *_FOV is extra
    // degrees of field of view, *_EASE is how fast an effect fades in. TURN / WHIP / BURST are
    // the three kinds of kick, each one has its own pull so they can be tuned alone
    private static final float FOLLOW_RATE = 0.16F;
    private static final float MAX_LAG = 16.0F * Mth.DEG_TO_RAD;
    private static final float MAX_FRAME_TICKS = 4.0F;
    private static final float BASE_DISTANCE = 7.5F;
    private static final float THRUST_PULL = 2.0F;
    private static final float THRUST_FOV = 8.0F;
    private static final float BOOST_FOLLOW = 0.12F;
    private static final float SUPER_FOV = 7.0F;
    private static final float BOOM_FOV = 4.0F;
    private static final float TURN_FOLLOW = 0.08F;
    private static final float WHIP_FOLLOW = 0.45F;
    private static final float TURN_HOLD = 0.8F;
    private static final float TURN_PULL = 3.5F;
    private static final float BURST_PUSH = -1.5F;
    private static final float TURN_FOV = 8.0F;
    private static final float TURN_EASE = 0.25F;
    private static final float BURST_EASE = 0.5F;
    private static final float TURN_PAN = 24.0F * Mth.DEG_TO_RAD;
    private static final float COCKPIT_FOLLOW = 0.3F;
    private static final float DRIFT_GAIN = 0.9F;
    private static final float DRIFT_MAX = 2.2F;
    private static final float DRIFT_EASE = 0.12F;
    private static final float FOV_FOLLOW = 0.4F;
    private static final float FOV_RELEASE = 0.25F;
    private static final float FOV_SETTLE = 0.01F;
    private static final float TURN_DRIFT = 1.6F;

    private static final Quaternionf current = new Quaternionf();
    private static final Quaternionf anchor = new Quaternionf();
    private static final long KEEP_MILLIS = 10000L;
    private static final float SNAP_DOT = 0.9848F;

    private static UUID trackedShipUuid;
    private static UUID lastTrackedShipUuid;
    private static long lostAt;
    private static float boost;
    private static float superBoost;
    private static float fovOffset;
    private static int lastStage;
    private static boolean whipping;
    private static float hold;
    private static float pullStrength;
    private static float turnFov;
    private static float turnWave;
    private static float panYawRadians;
    private static float driftX;
    private static float driftY;

    private ShipCameraLag() {
    }

    public static void update(Spaceship spaceship, float partialTick, float frameTicks) {
        Quaternionf target = spaceship.getRotations(partialTick);

        Quaternionf align = ShipHandoff.consumeAlign();

        if (align != null) {
            if (spaceship.getUUID().equals(lastTrackedShipUuid)) {
                current.premul(align).normalize();
                trackedShipUuid = lastTrackedShipUuid;
            } else {
                trackedShipUuid = null;
                lastTrackedShipUuid = null;
            }
        }

        if (!spaceship.getUUID().equals(trackedShipUuid)) {
            boolean resumed = spaceship.getUUID().equals(lastTrackedShipUuid) && Util.getMillis() - lostAt < KEEP_MILLIS;

            trackedShipUuid = spaceship.getUUID();
            lastTrackedShipUuid = trackedShipUuid;

            if(!resumed) {
                current.set(target);
                boost = 0.0F;
                superBoost = 0.0F;
                clearTurn();
                ShipCameraShake.clear();
                return;
            }
        }

        if (ShipHandoff.recent() && Math.abs(current.dot(target)) < SNAP_DOT) {
            current.set(target);
            boost = 0.0F;
            superBoost = 0.0F;
            clearTurn();
        }

        float frame = Mth.clamp(frameTicks, 0.0F, MAX_FRAME_TICKS);

        ShipEffects.Frame effects = ShipEffects.frame(spaceship, partialTick);
        superBoost = effects.superLevel();
        ShipCameraShake.update(effects, frame, turnWave);

        boost += (Mth.clamp(spaceship.getThrottle(), 0.0F, 1.0F) - boost)*(1.0F-(float) Math.exp(-BOOST_FOLLOW * frame));

        int stage = spaceship.getController().getTurnStage();
        boolean cockpit = Minecraft.getInstance().options.getCameraType().isFirstPerson();
        turnWave = stage == SpaceshipController.TURN_PITCH ? (float) Math.sin(Math.PI * spaceship.getController().getTurnProgress()) : 0.0F;

        if (stage != SpaceshipController.TURN_NONE && lastStage == SpaceshipController.TURN_NONE) {
            anchor.set(current);
        }

        if (stage == SpaceshipController.TURN_BURST) {
            whipping = true;
        }

        lastStage = stage;
        updateTurn(stage, frame, cockpit);
        if (hold > 0.0F) {
            target.slerp(anchor, hold);
        }

        if (panYawRadians != 0.0F) target.rotateY(panYawRadians);

        float rate = FOLLOW_RATE;

        if (whipping) {
            rate = WHIP_FOLLOW;
        } else if (cockpit && stage == SpaceshipController.TURN_PITCH) {
            rate = COCKPIT_FOLLOW;
        } else if (hold > 0.0F) rate = Mth.lerp(hold / TURN_HOLD, FOLLOW_RATE, TURN_FOLLOW);

        float follow = 1.0F - (float) Math.exp(-rate * frame);
        current.slerp(target, follow);

        float angle = angleBetween(current, target);
        float limit=whipping || hold > 0.0F || stage != SpaceshipController.TURN_NONE ? Mth.PI : MAX_LAG;

        if (angle > limit) {
            current.slerp(target, 1.0F - limit / angle);
        }
        if (whipping && stage == SpaceshipController.TURN_NONE && angle < MAX_LAG) {
            whipping = false;
        }
        current.normalize();
        updateDrift(spaceship, frame);
        updateFov(frame);
    }

    private static void updateFov(float frame) {
        float target = THRUST_FOV * boost + SUPER_FOV * superBoost + BOOM_FOV * ShipCameraShake.kick() + turnFov;

        fovOffset += (target - fovOffset) * (1.0F - (float) Math.exp(-FOV_FOLLOW * frame));
    }

    public static void release(float frameTicks) {
        if(fovOffset == 0.0F) {
            return;
        }

        fovOffset *= (float) Math.exp(-FOV_RELEASE * Mth.clamp(frameTicks, 0.0F, MAX_FRAME_TICKS));

        if(Math.abs(fovOffset) < FOV_SETTLE) {
            fovOffset = 0.0F;
        }
    }

    private static void updateDrift(Spaceship spaceship, float frame) {
        Vector3f right = new Vector3f(1.0F, 0.0F, 0.0F).rotate(current);
        Vector3f upVector = new Vector3f(0.0F, 1.0F, 0.0F).rotate(current);
        Vec3 motion = spaceship.getDeltaMovement();

        float sideSpeed = (float) (motion.x * right.x + motion.y * right.y + motion.z * right.z);
        float riseSpeed = (float) (motion.x*upVector.x + motion.y * upVector.y + motion.z * upVector.z);
        float side = Mth.clamp(-sideSpeed * DRIFT_GAIN, -DRIFT_MAX, DRIFT_MAX) + TURN_DRIFT * turnWave;
        float rise = Mth.clamp(-riseSpeed * DRIFT_GAIN, -DRIFT_MAX*0.6F, DRIFT_MAX * 0.6F);
        float ease = 1.0F - (float) Math.exp(-DRIFT_EASE * frame);

        driftX += (side-driftX) * ease;
        driftY += (rise - driftY) * ease;
    }

    public static Vec3 drift() {
        if(trackedShipUuid == null) {
            return Vec3.ZERO;
        }

        Vector3f right = new Vector3f(1.0F, 0.0F, 0.0F).rotate(current);
        Vector3f upVector = new Vector3f(0.0F, 1.0F, 0.0F).rotate(current);
        return new Vec3(
                right.x * driftX + upVector.x * driftY,
                right.y * driftX + upVector.y * driftY,
                right.z * driftX + upVector.z * driftY
        );
    }

    public static void clear() {
        if (trackedShipUuid != null) {
            lostAt = Util.getMillis();
        }

        trackedShipUuid = null;
    }

    public static void reset() {
        trackedShipUuid = null;
        lastTrackedShipUuid = null;
        boost = 0.0F;
        superBoost = 0.0F;
        fovOffset=0.0F;
        clearTurn();
        ShipCameraShake.clear();
    }

    private static void clearTurn() {
        lastStage=SpaceshipController.TURN_NONE;
        whipping = false;
        hold=0.0F;
        pullStrength = 0.0F;
        turnFov = 0.0F;
        turnWave = 0.0F;
        panYawRadians = 0.0F;
        driftX = 0.0F;
        driftY = 0.0F;
    }

    private static void updateTurn(int stage, float frame, boolean cockpit) {
        boolean turning = stage == SpaceshipController.TURN_PITCH;
        float holdTgt = turning && !cockpit ? TURN_HOLD : 0.0F;
        float pullTgt = 0.0F;
        float fovTarget = TURN_FOV * turnWave;
        float panTarget = cockpit ? 0.0F : TURN_PAN * turnWave;

        if(turning && !cockpit) {
            pullTgt = TURN_PULL * (0.5F + 0.5F * turnWave);
        } else if (stage == SpaceshipController.TURN_BURST && !cockpit) pullTgt = BURST_PUSH;

        float ease = 1.0F - (float) Math.exp(-TURN_EASE * frame);
        float holdEase = stage == SpaceshipController.TURN_BURST ? 1.0F - (float) Math.exp(-BURST_EASE * frame) : ease;

        hold += (holdTgt - hold) * holdEase;
        pullStrength += (pullTgt - pullStrength) * ease;
        turnFov += (fovTarget - turnFov) * ease;
        panYawRadians += (panTarget - panYawRadians) * ease;

        if (hold < 0.001F) {
            hold = 0.0F;
        }

        if (Math.abs(panYawRadians) < 0.001F) {
            panYawRadians = 0.0F;
        }
    }

    public static boolean isActive(){
        return trackedShipUuid != null;
    }

    public static float distance() {
        return BASE_DISTANCE + THRUST_PULL * boost + pullStrength;
    }

    public static float fovBoost(){
        return fovOffset;
    }

    public static Quaternionf rotation(Spaceship spaceship, float partialTick){
        if (!spaceship.getUUID().equals(trackedShipUuid)) {
            return spaceship.getRotations(partialTick);
        }

        return new Quaternionf(current).mul(ShipCameraShake.rotation());
    }

    private static float angleBetween(Quaternionf first, Quaternionf second) {
        float dotProduct = first.x * second.x + first.y * second.y + first.z*second.z + first.w*second.w;
        return 2.0F * (float) Math.acos(Math.min(1.0F, Math.abs(dotProduct)));
    }
}
