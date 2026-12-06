package net.distant.cosmos.core.client.render.universe.sky.atmosphere;

import net.distant.cosmos.CosmosMod;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import org.lwjgl.opengl.GL15;
import org.lwjgl.opengl.GL33;

import java.util.HashMap;
import java.util.Map;

// temporary gpu stopwatch for the sky passes. prints the average gpu time of each pass every few seconds to the log and chat
// so we stop guessing which one is slow. turn it off by setting ENABLED to false once the numbers are in
public final class SkyPassTimer {

    public static final SkyPassTimer SHARED = new SkyPassTimer();

    static final boolean ENABLED = false;
    private static final long REPORT_EVERY_NANOS = 6_000_000_000L;

    private static final class PassStats {
        int queryId;
        boolean waitingForResult;
        long totalGpuNanos;
        int samples;
    }

    private final Map<String, PassStats> passes = new HashMap<>();
    private long lastReportNanos = System.nanoTime();
    private boolean unsupported;
    private PassStats activeSegment;

    // segments must not overlap, gl only allows one time elapsed query at once
    public void begin(String passName) {
        if (!ENABLED || unsupported) return;
        PassStats stats = passes.computeIfAbsent(passName, name -> new PassStats());
        try {
            // a segment that never got its end (early return, exception) must not block the timer forever
            if (activeSegment != null) {
                GL15.glEndQuery(GL33.GL_TIME_ELAPSED);
                activeSegment.waitingForResult = true;
                activeSegment = null;
            }
            collect(stats);
            if (stats.waitingForResult) return;
            if (stats.queryId == 0) stats.queryId = GL15.glGenQueries();
            GL15.glBeginQuery(GL33.GL_TIME_ELAPSED, stats.queryId);
            activeSegment = stats;
        } catch (RuntimeException | LinkageError noQueries) {
            unsupported = true;
        }
    }

    public void end(String passName) {
        if (!ENABLED || unsupported) return;
        PassStats stats = passes.get(passName);
        if (stats == null || stats != activeSegment) return;
        try {
            GL15.glEndQuery(GL33.GL_TIME_ELAPSED);
            stats.waitingForResult = true;
        } catch (RuntimeException | LinkageError noQueries) {
            unsupported = true;
        }
        activeSegment = null;
        report();
    }

    void time(String passName, Runnable pass) {
        begin(passName);
        pass.run();
        end(passName);
    }

    private void collect(PassStats stats) {
        if (!stats.waitingForResult) return;
        if (GL15.glGetQueryObjecti(stats.queryId, GL15.GL_QUERY_RESULT_AVAILABLE) == 0) return;
        stats.totalGpuNanos += GL33.glGetQueryObjectui64(stats.queryId, GL15.GL_QUERY_RESULT);
        stats.samples++;
        stats.waitingForResult = false;
    }

    private void report() {
        long nowNanos = System.nanoTime();
        if (nowNanos - lastReportNanos < REPORT_EVERY_NANOS) return;
        lastReportNanos = nowNanos;

        StringBuilder line = new StringBuilder("[cosmos sky gpu ms/frame]");
        for (Map.Entry<String, PassStats> entry : passes.entrySet()) {
            PassStats stats = entry.getValue();
            double averageMillis = stats.samples == 0 ? 0.0 : stats.totalGpuNanos / (double) stats.samples / 1_000_000.0;
            line.append(' ').append(entry.getKey()).append('=').append(String.format("%.3f", averageMillis));
            stats.totalGpuNanos = 0L;
            stats.samples = 0;
        }
        CosmosMod.LOGGER.info(line.toString());
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player != null) minecraft.player.displayClientMessage(Component.literal(line.toString()), false);
    }
}
