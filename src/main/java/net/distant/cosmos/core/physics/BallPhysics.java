package net.distant.cosmos.core.physics;

import net.distant.cosmos.core.physics.grenade.GrenadePhase;
import net.minecraft.util.Mth;
import org.joml.Vector3f;

public final class BallPhysics {

    private static final float DEGREES_PER_RADIAN = 180f / (float) Math.PI;
    private static final float GROUND_SPIN_BLEND = 0.35f;
    private static final float AIR_SPIN_BLEND = 0.12f;
    private static final float SPIN_CUTOFF = 0.05f;
    private static final float THROW_SPIN_FACTOR = 14f;
    private static final float THROW_SPIN_JITTER = 0.25f;
    private static final float LEVEL_SNAP = 0.05f;

    // rotation in degrees, prev* is last tick so the renderer can interpolate. angVel = degrees per tick
    // pretty much a tiny fake rigid body, no real physics here, just enough to look like it rolls
    public float rotX = 0f,rotY = 0f, rotZ = 0f;
    public float prevRotX = 0f, prevRotY = 0f, prevRotZ = 0f;
    public float angVelX = 0f, angVelY = 0f, angVelZ = 0f;
    // velocity from the end of last tick. vanilla has already killed the speed on the axis we hit by the time we run, so bounces use this
    public double lastVx = 0.0, lastVy = 0.0, lastVz = 0.0;
    // how many ticks in a row its been lying on the ground
    public int restTicks = 0;
    public float radius=BallConstants.RADIUS;

    // black hole grenade stuff, lives here so it gets synced with the rotation
    public GrenadePhase grenadePhase = GrenadePhase.NONE;
    public int phaseTicks=0;
    public float blackholeScale = 0f;
    public float prevBlackholeScale = 0f;
    // true once the server sent us the grenade state by packet (dedicated server, no server copy to mirror)
    public boolean serverDriven = false;

    // package private on purpose, only the registry makes these
    BallPhysics(){}

    // wrapDegrees so it takes the short way round instead of spinning back 350 degrees
    public static float lerpAngle(float previous, float current, float partialTick){
        return previous + Mth.wrapDegrees(current - previous)*partialTick;
    }

    public Vector3f renderRotation(float partialTick){
        return new Vector3f(
                lerpAngle(prevRotX, rotX, partialTick),
                lerpAngle(prevRotY, rotY, partialTick),
                lerpAngle(prevRotZ, rotZ, partialTick));
    }

    // spin axis is perpendicular to the throw direction (same as rolling), plus +-25% random so no two throws look the same
    public void applyThrowSpin(float deltaX, float deltaZ, float throwSpeed) {
        float spinBase = throwSpeed * THROW_SPIN_FACTOR;
        float jitter = spinBase * THROW_SPIN_JITTER;

        angVelX = deltaZ * spinBase + (float) (Math.random() * jitter * 2 - jitter);
        angVelZ = -deltaX * spinBase + (float) (Math.random() * jitter*2 - jitter);
        angVelY = (float) (Math.random() * jitter * 2-jitter);

        restTicks = 0;
    }

    // rolling: target spin = speed / radius (radians to degrees). angVel eases toward it, faster on the ground
    // yaw spin just decays and snaps to 0 under the cutoff
    public void tickRotation(boolean grounded, double velocityX, double velocityZ) {
        savePreviousRotation();

        float rollX = (float) (velocityZ / radius) * DEGREES_PER_RADIAN;
        float rollZ = -(float) (velocityX / radius) * DEGREES_PER_RADIAN;
        float spinBlend = grounded ? GROUND_SPIN_BLEND : AIR_SPIN_BLEND;
        float yawDrag = grounded ? BallConstants.GROUND_SPIN_DRAG : BallConstants.AIR_SPIN_DRAG;

        angVelX = angVelX + (rollX - angVelX)*spinBlend;
        angVelZ = angVelZ + (rollZ - angVelZ) * spinBlend;
        angVelY *= yawDrag;
        if (Math.abs(angVelY) < SPIN_CUTOFF) angVelY = 0f;

        rotX = (rotX + angVelX) % 360f;
        rotY = (rotY + angVelY) % 360f;
        rotZ = (rotZ + angVelZ) % 360f;
    }

    public void remember(double rememberedX, double rememberedY, double rememberedZ) {
        lastVx = rememberedX;
        lastVy = rememberedY;
        lastVz = rememberedZ;
    }

    public void forgetVelocity() {
        remember(0.0, 0.0, 0.0);
    }

    // copies rotation + grenade state from another BallPhysics (the synced one). used for the client copy
    public void mirror(BallPhysics syncedPhysics) {
        savePreviousRotation();
        rotX = syncedPhysics.rotX;
        rotY = syncedPhysics.rotY;
        rotZ = syncedPhysics.rotZ;

        prevBlackholeScale = blackholeScale;
        blackholeScale = syncedPhysics.blackholeScale;
        grenadePhase = syncedPhysics.grenadePhase;
        phaseTicks = syncedPhysics.phaseTicks;
    }

    // same as mirror but from raw packet values (no BallPhysics to copy from on a dedicated server), prev* are kept so the 20hz updates still interpolate
    public void receive(float rotXDegrees, float rotYDegrees, float rotZDegrees, GrenadePhase incomingPhase, int incomingPhaseTicks, float incomingScale) {
        savePreviousRotation();
        setRotation(rotXDegrees, rotYDegrees, rotZDegrees);
        prevBlackholeScale = blackholeScale;
        blackholeScale = incomingScale;
        grenadePhase = incomingPhase;
        phaseTicks = incomingPhaseTicks;
        serverDriven = true;
    }

    // eases x and z rotation back to 0 so the ball ends up upright, snaps when close. used by the grenade while it floats
    public void levelOut(float levelBlend) {
        savePreviousRotation();
        rotX += Mth.wrapDegrees(-rotX) * levelBlend;
        rotZ += Mth.wrapDegrees(-rotZ) * levelBlend;
        if (Math.abs(rotX) < LEVEL_SNAP) rotX = 0f;
        if (Math.abs(rotZ) < LEVEL_SNAP) rotZ = 0f;
        clearSpin();
    }


    public void spinYaw(float yawDegrees) {
        savePreviousRotation();
        rotY = (rotY + yawDegrees) % 360f;
    }

    public void setRotation(float rotXDegrees, float rotYDegrees, float rotZDegrees) {
        rotX = rotXDegrees;
        rotY = rotYDegrees;
        rotZ = rotZDegrees;
    }

    // prev = current so the renderer doesnt interpolate a jump
    public void freezeRotation(){
        prevRotX = rotX;
        prevRotY = rotY;
        prevRotZ = rotZ;
        clearSpin();
        restTicks = 0;
    }

    public void clearSpin() {
        angVelX = 0f;
        angVelY = 0f;
        angVelZ = 0f;
    }

    private void savePreviousRotation() {
        prevRotX = rotX;
        prevRotY = rotY;
        prevRotZ = rotZ;
    }
}