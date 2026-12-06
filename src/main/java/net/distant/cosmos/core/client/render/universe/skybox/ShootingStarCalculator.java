package net.distant.cosmos.core.client.render.universe.skybox;

import net.soul.shade.api.uniform.SoulUniformMap;
import org.joml.Vector3f;

import java.util.Random;

public class ShootingStarCalculator {

    public static final int MAX_STARS = 20;

    static final float EVENT_PERIOD = 60.0f;
    static final float STAR_DURATION = 1.6f;

    //private static final float RAID_CHANCE = 0.2f;
    private static final float RAID_CHANCE = 0.12f;
    private static final float IDLE_CHANCE = 0.35f;

    private final Random random = new Random();
    private final ShootingStarEvent event = new ShootingStarEvent();
    private final StarUniformUploader uploader = new StarUniformUploader();

    private long lastCycle = Long.MIN_VALUE;

    private final Vector3f[] starts = new Vector3f[MAX_STARS];
    private final Vector3f[] tangents = new Vector3f[MAX_STARS];
    private final float[] lengths = new float[MAX_STARS];
    private final float[] progress = new float[MAX_STARS];

    public ShootingStarCalculator() {
        for (int i = 0; i < MAX_STARS; i++) {
            starts[i] = new Vector3f();
            tangents[i] = new Vector3f();
        }
    }

    public int upload(SoulUniformMap uniforms, double time) {
        long cycle = (long) Math.floor(time / EVENT_PERIOD);

        if(cycle != lastCycle) {
            lastCycle = cycle;
            random.setSeed(cycle);
            event.generate(random, rollTonight());
        }

        // subtract in double first, float time gets mushy after a few hours ingame
        float cycleTime = (float) (time - cycle * (double) EVENT_PERIOD);

        int count = event.collect(cycleTime, starts, tangents, lengths, progress);
        // system.out.println("stars " + count);
        uploader.upload(uniforms, count, starts, tangents, lengths, progress);

        return count;
    }

    private ShootingStarEvent.Type rollTonight() {
        float roll = random.nextFloat();

        if (roll < RAID_CHANCE) return ShootingStarEvent.Type.RAID;
        if(roll >= RAID_CHANCE+IDLE_CHANCE) return ShootingStarEvent.Type.LONE;

        return ShootingStarEvent.Type.NONE;
    }

    public void clearCache() {
        lastCycle = Long.MIN_VALUE;
        event.reset();
    }
}
