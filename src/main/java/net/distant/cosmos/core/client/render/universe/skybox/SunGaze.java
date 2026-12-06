package net.distant.cosmos.core.client.render.universe.skybox;

import org.joml.Vector3f;

final class SunGaze {

    // dot of camera forward and sun dir, 0.819 is about 35 degrees
    private static final float DOT_THRESHOLD = 0.819f;
    private static final float DOT_RANGE = 1.0f - DOT_THRESHOLD;
    // seconds to fill when staring right at it / to drain when looking away
    private static final float FILL_SECONDS = 2.0f;
    private static final float RECOVER_SECONDS = 6.0f;
    private float time;
    private long lastNanos = -1L;

    float time() {
        return time;
    }

    // time builds up while the camera looks near the sun and drains slower when you look away,
    // 0..1 and the shader gets it as SunGazeTime. delta is capped so a hitch doesnt fill it
    void update(Vector3f cameraForward, Vector3f sunDirection) {
        long now = System.nanoTime();
        float dt = lastNanos < 0L ? 1f / 60f : Math.min((now - lastNanos) / 1_000_000_000f, 0.05f);
        lastNanos = now;

        float facing = Math.max(0f, (cameraForward.dot(sunDirection) - DOT_THRESHOLD) / DOT_RANGE);
        if(facing > 0f) time = Math.min(time + dt*facing * (1f / FILL_SECONDS),1.0f);
        else time = Math.max(time - dt * (1f / RECOVER_SECONDS), 0.0f);
    }
    void reset(){
        time= 0.0f;
        lastNanos = -1L;
    }
}
