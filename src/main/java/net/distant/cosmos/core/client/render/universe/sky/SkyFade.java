package net.distant.cosmos.core.client.render.universe.sky;

public final class SkyFade {

    // starts as NaN so the first update just snaps to the target
    // cap on the frame step (seconds) so a lag spike wont jump the whole fade
    private static final double MAX_STEP = 0.1;
    // closer than this to the target = just snap
    private static final float SETTLE = 0.002F;

    private final double riseSeconds;
    private final double fallSeconds;

    private float currentFade = Float.NaN;
    private long lastNanos;

    public SkyFade(double riseSeconds, double fallSeconds){
        this.riseSeconds = riseSeconds;
        this.fallSeconds = fallSeconds;
    }

    public void reset(float start) {
        currentFade=start;
        lastNanos = 0L;
    }

    public float update(float target) {
        long now = System.nanoTime();
        double step = lastNanos == 0L ? 0.0 : Math.min((now - lastNanos)*1.0e-9,MAX_STEP);
        lastNanos= now;

        if(Float.isNaN(currentFade)) {
            currentFade = target;
            return currentFade;
        }

        double seconds = target > currentFade ? riseSeconds : fallSeconds;

        if(seconds <= 0.0){
            currentFade= target;
            return currentFade;
        }
        // exp so it eases the same at any framerate
        currentFade += (float) ((target - currentFade) * (1.0 - Math.exp(-step / seconds)));

        if(Math.abs(target - currentFade) < SETTLE) {
            currentFade = target;
        }
        return currentFade;
    }
}
