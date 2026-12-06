package net.distant.cosmos.core.ship.controller;

import net.minecraft.util.Mth;
import org.joml.Matrix3f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import javax.annotation.Nullable;

// pure maths for AdvancedController, nothing here touches ship state now unlike befor
final class FlightMath {

    private FlightMath() {}

    private static final float HEADING_MIN = 0.3F;
    static final float LANDING_LIMIT = 25.0F;
    private static final float LANDING_TILT_RESPONSE = 0.12F;
    private static final float RATE_RELEASE = 0.3F;
    private static final float RATE_RESPONSE = 0.4F;
    private static final float THROTTLE_RISE = 0.16F;
    private static final float THROTTLE_FALL = 0.25F;
    private static final double REVERSE_BURN_RATIO = 0.1D;
    private static final double REVERSE_MIN_BURN = 0.05D;
    private static final double REVERSE_MAX_BURN = 0.3D;
    private static final double BRAKE_VISIBLE_FROM = 0.25D;
    private static final double BRAKE_VISIBLE_FULL = 1.2D;

    // projects the vector onto the plane perpendicular to the normal and returns it normalised. Returns null when the vector is too short or too close to the normal to define a heading
    @Nullable
    static Vector3f tangent(Vector3f vector, Vector3f normal) {
        float length = vector.length();

        if(length < 1.0E-4F) return null;

        Vector3f flat=new Vector3f(vector).fma(-vector.dot(normal), normal);
        float flatLength = flat.length();

        // mostly along the normal = no real heading, give up
        if (flatLength / length < HEADING_MIN) {
            return null;
        }

        return flat.div(flatLength);
    }

    // builds an orientation with the given up axis whose forward axis follows the heading. Both inputs are expected to be unit length and perpendicular
    static Quaternionf frame(Vector3f upVector, Vector3f heading) {
        Vector3f right = new Vector3f(heading).cross(upVector).normalize();
        Vector3f back = new Vector3f(right).cross(upVector).normalize();

        return new Quaternionf().setFromNormalized(new Matrix3f(
                right.x, right.y, right.z,
                upVector.x, upVector.y, upVector.z,
                back.x, back.y, back.z
        )).normalize();
    }

    // eases the landing tilt toward the input axis scaled to LANDING_LIMIT and snaps to the target once it is within 0.01
    static float tilt(float current, float axis) {
        float target = Mth.clamp(axis, -1.0F, 1.0F)*LANDING_LIMIT;
        float nextSmoothedInput = current + (target - current) * LANDING_TILT_RESPONSE;
        return Math.abs(target - nextSmoothedInput) < 0.01F ? target : nextSmoothedInput;
    }

    // smoothstep for values between 0 and 1
    static float smooth(float unitFraction){
        return unitFraction * unitFraction * (3.0F - 2.0F * unitFraction);
    }

    static float approach(float current, float target) {
        float factor = target == 0.0F ? RATE_RELEASE : RATE_RESPONSE;
        float nextSmoothedInput = current + (target - current) * factor;
        return Math.abs(target - nextSmoothedInput) < 0.001F ? target : nextSmoothedInput;
    }

    // the throttle rises more slowly than it falls, so it spools up gradually and cuts back quickly
    static float approachThrottle(float current, float target){
        float factor = target > current ? THROTTLE_RISE : THROTTLE_FALL;
        float nextSmoothedInput = current + (target - current) * factor;
        return Math.abs(target - nextSmoothedInput) < 0.001F ? target : nextSmoothedInput;
    }

    public static double burnFor(double speed) {
        return Mth.clamp(speed * REVERSE_BURN_RATIO, REVERSE_MIN_BURN, REVERSE_MAX_BURN);
    }

    public static float brakeStrength(double speed) {
        // only for the visuals, the real burn is burnFor
        float fade = (float) Mth.clamp((speed - BRAKE_VISIBLE_FROM) / (BRAKE_VISIBLE_FULL - BRAKE_VISIBLE_FROM), 0.0D, 1.0D);
        return fade * fade * (3.0F - 2.0F * fade);
    }
}
