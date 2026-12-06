package net.distant.cosmos.core.client.render.universe.skybox;

import org.joml.Vector3f;

import java.util.Random;

final class ShootingStarEvent {

    static final int RAID_STAR_COUNT = ShootingStarCalculator.MAX_STARS;

    private static final float RAID_WINDOW = 10.0f;
    private static final float RAID_SPREAD = 0.8f;

    enum Type {
        NONE,
        LONE,
        RAID
    }

    private Type type = Type.NONE;

    private final Vector3f[] directions = new Vector3f[RAID_STAR_COUNT];
    private final Vector3f[] tangents = new Vector3f[RAID_STAR_COUNT];
    private final float[] lengths = new float[RAID_STAR_COUNT];
    private final float[] delays = new float[RAID_STAR_COUNT];

    private final Vector3f raidDirection = new Vector3f();
    private final Vector3f raidTangent = new Vector3f();
    private final Vector3f raidNormal = new Vector3f();
    private final Vector3f spreadDir = new Vector3f();

    private final Vector3f axis = new Vector3f();
    private final Vector3f side = new Vector3f();
    private final Vector3f trailUpAxis = new Vector3f();

    ShootingStarEvent() {
        for(int i = 0; i < RAID_STAR_COUNT; i++) {
            directions[i] = new Vector3f();
            tangents[i] = new Vector3f();
        }
    }

    void generate(Random random, Type type) {
        this.type = type;

        switch (type) {
            case NONE -> {
            }
            case LONE -> generateLone(random);
            case RAID -> generateRaid(random);
        }
    }

    void reset() {
        type = Type.NONE;
    }

    int collect(float time, Vector3f[] outDirections, Vector3f[] outTangents,
                float[] outLengths, float[] outProgress) {
        if (type == Type.NONE) return 0;
        if (type == Type.RAID && time > RAID_WINDOW) return 0;

        int slots = type == Type.LONE ? 1 : RAID_STAR_COUNT;
        int count = 0;

        for (int i = 0; i < slots; i++) {
            float elapsed = time - delays[i];

            if(elapsed < 0.0f || elapsed > ShootingStarCalculator.STAR_DURATION) continue;

            outDirections[count].set(directions[i]);
            outTangents[count].set(tangents[i]);
            outLengths[count] = lengths[i];
            outProgress[count] = elapsed / ShootingStarCalculator.STAR_DURATION;

            count++;
        }

        return count;
    }

    private void generateLone(Random random) {
        delays[0] = random.nextFloat()
                * (ShootingStarCalculator.EVENT_PERIOD - ShootingStarCalculator.STAR_DURATION);

        randomDirection(random, directions[0]);
        perpendicularDirection(directions[0], random, tangents[0]);

        lengths[0] = 0.35f + random.nextFloat() * 0.4f;
    }

    private void generateRaid(Random random) {
        randomDirection(random, raidDirection);
        perpendicularDirection(raidDirection, random, raidTangent);

        raidNormal.set(raidDirection).cross(raidTangent).normalize();

        float latestStart = RAID_WINDOW - ShootingStarCalculator.STAR_DURATION;

        for (int i = 0; i < RAID_STAR_COUNT; i++) {
            delays[i] = random.nextFloat() * latestStart;

            float ang = random.nextFloat() * (float) (Math.PI * 2.0);
            float spread = random.nextFloat() * RAID_SPREAD;

            float cos = (float) Math.cos(ang);
            float sin = (float) Math.sin(ang);

            spreadDir.set(
                    raidTangent.x * cos + raidNormal.x * sin,
                    raidTangent.y * cos + raidNormal.y * sin,
                    raidTangent.z * cos + raidNormal.z * sin
            );

            directions[i].set(
                    raidDirection.x + spreadDir.x * spread,
                    raidDirection.y + spreadDir.y * spread,
                    raidDirection.z + spreadDir.z * spread
            ).normalize();

            // after the spread tan isnt 90 deg to the start dir anymore, push that part out
            float proj = raidTangent.dot(directions[i]);

            tangents[i].set(
                    raidTangent.x - directions[i].x * proj,
                    raidTangent.y - directions[i].y * proj,
                    raidTangent.z - directions[i].z * proj
            ).normalize();

            //lengths[i] = 0.4f + random.nextFloat() * 0.6f;
            lengths[i] = 0.4f + random.nextFloat() * 0.4f;
        }
    }

    private static void randomDirection(Random random, Vector3f out) {
        float ang = random.nextFloat() * (float) (Math.PI * 2.0);
        float height = random.nextFloat() * 2.0f - 1.0f;
        float rad = (float) Math.sqrt(1.0f - height*height);

        out.set(
                rad * (float) Math.cos(ang),
                height,
                rad * (float) Math.sin(ang)
        );
    }

    private void perpendicularDirection(Vector3f dir, Random random, Vector3f out) {
        // y up near the poles makes the cross zero so x there
        if(Math.abs(dir.y) < 0.99f) {
            axis.set(0.0f, 1.0f, 0.0f);
        } else {
            axis.set(1.0f, 0.0f, 0.0f);
        }

        axis.cross(dir, side).normalize();
        dir.cross(side, trailUpAxis).normalize();

        float ang = random.nextFloat() * (float) (Math.PI * 2.0);
        float cos = (float) Math.cos(ang);
        float sin = (float) Math.sin(ang);

        out.set(
                side.x * cos + trailUpAxis.x * sin,
                side.y * cos + trailUpAxis.y * sin,
                side.z * cos + trailUpAxis.z * sin
        ).normalize();
    }
}
