package net.distant.cosmos.core.client.render.universe.sky.motion;

import net.distant.cosmos.api.universe.data.sky.SkyBody;
import net.minecraft.util.Mth;
import org.joml.Vector3f;

public final class SkyPhase {


    // light gets put this far away so it acts like a directional one more or less
    public static final float LIGHT_DISTANCE = 100000f;

    private static final long TICKS_PER_DAY= 24000L;

    private final Vector3f toCam = new Vector3f();
    private final Vector3f tan = new Vector3f();
    private final Vector3f refAxis = new Vector3f();

    private final SkyMotion motion;

    public SkyPhase(SkyMotion motion) {
        this.motion = motion;
    }

    public Vector3f lightPosition(Vector3f widget,
                                  Vector3f bodyPosition,
                                  Vector3f camPos,
                                  int phases,
                                  float tiltDegrees,
                                  double dayTime,
                                  SkyBody body){
        camPos.sub(bodyPosition,toCam);
        if(toCam.lengthSquared() < 1e-6f) toCam.set(0f, 0f, 1f);
        else toCam.normalize();

        // pick a ref axis that isnt parallel to toCamera or the cross comes out zero
        if (Math.abs(toCam.y) > 0.99f) refAxis.set(1f,0f, 0f);
        else refAxis.set(0f, 1f, 0f);

        toCam.cross(refAxis, tan).normalize();
        float twist = motion.twist(body, toCam, tan);
        tan.rotateAxis((tiltDegrees + twist) * Mth.DEG_TO_RAD,toCam.x, toCam.y, toCam.z);

        // light goes round the body in a circle: angle 0 = from the camera side (full),
        // half way = from behind. tangent is tilted by tiltDegrees + twist so the phase
        // isnt allways left to right
        float angle = (float) (cycle(phases, dayTime) * Mth.TWO_PI);
        float toward = Mth.cos(angle);
        float across = Mth.sin(angle);
        return widget.set(toCam).mul(toward)
                .fma(across, tan)
                .mul(LIGHT_DISTANCE)
                .add(bodyPosition);
    }
    // 0..1 through the phases cycle, one phase = one day. the if keeps negatives positive
    private static double cycle(int phases, double dayTime) {
        double period = TICKS_PER_DAY * phases;
        double time = dayTime % period;
        if (time < 0.0) time += period;
        return time / period;
    }
}