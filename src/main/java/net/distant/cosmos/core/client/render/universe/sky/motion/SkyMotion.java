package net.distant.cosmos.core.client.render.universe.sky.motion;

import net.distant.cosmos.api.universe.data.sky.Orbit;
import net.distant.cosmos.api.universe.data.sky.Sky;
import net.distant.cosmos.api.universe.data.sky.SkyBody;
import org.joml.Vector3f;

import java.util.Arrays;
import java.util.IdentityHashMap;
import java.util.Map;

public final class SkyMotion {

    // time of day jumps (/time set, sleeping) would snap the orbits, so the jump is
    // stored as an offset per body and this decays it back to 0 with a damped spring.
    private static final int PITCH = MotionChannel.PITCH.ordinal();
    private static final int YAW =MotionChannel.YAW.ordinal();
    private static final int ROLL= MotionChannel.ROLL.ordinal();
    private static final int PHASE = MotionChannel.PHASE.ordinal();
    private static final int TWIST= MotionChannel.TWIST.ordinal();
    private static final int AXES = MotionChannel.values().length;
    // a change bigger than this in one update counts as a jump (degrees / ticks)
    private static final double JUMP_DEGREES = 0.15;
    private static final double JUMP_TICKS= 8.0;
    // omega = 2 / time, so around 0.55s for the smooth ones and 0.3s for twist
    private static final double SMOOTH_OMEGA = 2.0 / 0.55;
    private static final double TWIST_OMEGA = 2.0 / 0.3;
    // twist changes smaller than this (degrees) are ignored
    private static final double TWIST_LIMIT= 4.0;
    private static final double SETTLE = 1.0e-3;
    private static final double TICKS_PER_DAY = 24000.0;

    private final Map<SkyBody, Motion> motions=new IdentityHashMap<>();
    private final Motion skybox = new Motion();
    private final Vector3f prevTan = new Vector3f();
    private final Vector3f crs=new Vector3f();

    private SkyBody lastBody;
    private Motion lastMotion;
    private double lastDegrees = Double.NaN;
    private double lastTime = Double.NaN;
    private long lastNanos;
    private double step;
    private double smoothDecay;
    private double twistDecay;

    private static final class Motion {
        final double[] offsets = new double[AXES];
        final double[] velocity = new double[AXES];
        final Vector3f tangent = new Vector3f();
        boolean hasPreviousTwist;
        boolean active;
    }

    public void reset() {
        motions.clear();
        lastBody = null;
        lastMotion = null;
        Arrays.fill(skybox.offsets, 0.0);
        Arrays.fill(skybox.velocity, 0.0);
        skybox.active = false;
        lastDegrees=Double.NaN;
        lastTime = Double.NaN;
        lastNanos =0L;
    }
    public void update(float dayDegrees, double dayTime, Sky sky) {
        long now = System.nanoTime();
        prepare(lastNanos == 0L ? 0.0 : Math.min((now - lastNanos) * 1.0e-9, 0.1));
        lastNanos = now;

        double degreeStep = dayDegrees - lastDegrees;
        double tickStep = dayTime - lastTime;
        boolean turned = !Double.isNaN(degreeStep) && Math.abs(wrap(degreeStep, 360.0)) > JUMP_DEGREES;
        boolean skipped = !Double.isNaN(tickStep) && Math.abs(tickStep) > JUMP_TICKS;
        lastDegrees = dayDegrees;
        lastTime= dayTime;

        if(turned) shift(skybox, sky.skybox.speed.x, sky.skybox.speed.y, sky.skybox.speed.z, degreeStep);
        ease(skybox);

        for(SkyBody body : sky.bodies){
            Motion motion = find(body);
            if (motion == null) motion = track(body);
            if(turned) {
                Orbit orbit = body.orbit;
                shift(motion, orbit.speed.x, orbit.speed.y, orbit.speed.z, degreeStep);
            }
            if (skipped && body.hasPhases()) {
                motion.offsets[PHASE] =wrap(motion.offsets[PHASE] - tickStep, TICKS_PER_DAY * body.phases);
                motion.active = true;
            }
            ease(motion);
        }
    }

    public float offset(SkyBody body,MotionChannel channel) {
        Motion motion = find(body);
        return motion == null ? 0f : (float)motion.offsets[channel.ordinal()];
    }

    public double phaseOffset(SkyBody body) {
        Motion motion = find(body);
        return motion == null ? 0.0 : motion.offsets[PHASE];
    }

    // projects last frames tangent onto the new plane and measures the angle to this
    // frames tangent, if its more than TWIST_LIMIT its stored as a twist offset
    public float twist(SkyBody body, Vector3f normal, Vector3f tangent){
        Motion motion = find(body);
        if(motion == null) return 0f;

        if (motion.hasPreviousTwist) {
            float along = motion.tangent.dot(normal);
            prevTan.set(motion.tangent).fma(-along, normal);
            if (prevTan.lengthSquared() > 1.0e-6f) {
                prevTan.cross(tangent, crs);
                double angle = Math.toDegrees(Math.atan2(normal.dot(crs), prevTan.dot(tangent)));
                if (Math.abs(angle) > TWIST_LIMIT) {
                    motion.offsets[TWIST] = wrap(motion.offsets[TWIST] - angle, 360.0);
                    motion.active = true;
                }
            }
        }

        motion.tangent.set(tangent);
        motion.hasPreviousTwist = true;
        return (float) motion.offsets[TWIST];
    }

    public float skyboxOffset(MotionChannel channel){
        return (float) skybox.offsets[channel.ordinal()];
    }

    private Motion find(SkyBody body){
        if (body == lastBody) return lastMotion;
        Motion motion = motions.get(body);
        if (motion != null) {
            lastBody = body;
            lastMotion = motion;
        }
        return motion;
    }

    private Motion track(SkyBody body){
        Motion motion = new Motion();
        motions.put(body, motion);
        lastBody = body;
        lastMotion = motion;
        return motion;
    }

    private void prepare(double dt) {
        step = dt;
        if(dt <= 0.0) return;
        smoothDecay =decay(SMOOTH_OMEGA*dt);
        twistDecay=decay(TWIST_OMEGA * dt);
    }

    private static double decay(double omegaDt) {
        // cheap polynomial for exp(-omegaDt)
        return 1.0 / (1.0 + omegaDt + 0.48 * omegaDt * omegaDt + 0.235*omegaDt * omegaDt * omegaDt);
    }

    private void shift(Motion motion, double speedX,double speedY, double speedZ, double degrees) {
        motion.offsets[PITCH] = wrap(motion.offsets[PITCH] - speedX * degrees, 360.0);
        motion.offsets[YAW] = wrap(motion.offsets[YAW] - speedY * degrees, 360.0);
        motion.offsets[ROLL] = wrap(motion.offsets[ROLL] - speedZ * degrees,360.0);
        motion.active = true;
    }

    private void ease(Motion motion) {
        if(step <= 0.0 || !motion.active) return;
        boolean moving= false;
        for(int i = 0; i < AXES; i++){
            moving |= damp(motion, i);
        }
        motion.active = moving;
    }

    private boolean damp(Motion motion,int i){
        double offset = motion.offsets[i];
        double speed = motion.velocity[i];
        if (offset == 0.0 && speed == 0.0) return false;

        boolean twist = i == TWIST;
        double omega = twist ? TWIST_OMEGA : SMOOTH_OMEGA;
        double decay= twist ? twistDecay : smoothDecay;
        // critcally damped spring step, same idea as smoothdamp
        double carry = (speed + omega * offset) * step;

        speed=(speed - omega * carry) * decay;
        offset = (offset + carry) * decay;

        if(Math.abs(offset) < SETTLE && Math.abs(speed) < SETTLE) {
            motion.offsets[i] = 0.0;
            motion.velocity[i] = 0.0;
            return false;
        }
        motion.offsets[i] = offset;
        motion.velocity[i] = speed;
        return true;
    }

    private static double wrap(double unwrapped, double period) {
        double half = period * 0.5;
        double wrapped = unwrapped % period;
        if (wrapped > half) wrapped -= period;
        else if(wrapped < -half) wrapped += period;
        return wrapped;
    }
}