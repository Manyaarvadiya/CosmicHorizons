package net.distant.cosmos.core.client.render.universe.body.planet.layer.ring;

import net.soul.shade.api.uniform.SoulUniformArray;
import net.soul.shade.api.uniform.SoulUniformType;
import org.joml.Vector4f;

import java.util.ArrayList;
import java.util.List;

final class RingLodTiers {
    static final int COUNT = 5;
    static final int SHEAR_BUCKETS = 32;

    // 10 classes in a geometric ladder from 1/16 to 1 (step 16^(1/9) = 1.36), no sparse copies
    private static final float[] SIZE_RATIO = {10f / 24f, 16f / 24f, 20f / 24f, 22f / 24f, 1f};
    static final boolean[] TIER_BIG = {false, false, false, false, false};
    private static final float[] TAU_WEIGHT = {0.13f, 0.25f, 0.29f, 0.30f, 0.013f};
    private static final float[] REACH_SHARE = {0.05f, 0.085f, 0.17f, 0.33f, 1f};
    private static final float FAR_TIER_MIN_SIZE = 40f;
    private static final float TARGET_TAU = 1.80f;
    static final float HALO_WEIGHT = 0.03f;
    static final float HALO_REACH = 0.6f;
    private static final float MIN_REACH = 6.0f;
    // keep in sync with TIER_TAU_MIN_SHARE in ring/flat.fsh
    static final float TIER_TAU_MIN_SHARE = 0.04f;
    private static final int MAX_PARTICLES = 4_000_000;
    private static final float REACH_PER_EDGE = 521f;
    private static final float MEAN_PROJECTED_AREA = 1.5f;
    private static final double SHEAR_GAIN = 2.5;
    private static final double SHEAR_MIN_SPEED = 0.25;

    final float[] reach = new float[COUNT];
    final float[] edgeScale = new float[COUNT];
    final int[] radialCells = new int[COUNT];
    final int[] tangentCells = new int[COUNT];
    final float[] radialWindow = new float[COUNT];
    final float[] tangentWindow = new float[COUNT];
    final int[] firstInstance = new int[COUNT + 1];
    final float[] tau = new float[COUNT];
    final float[] edgeBlocks = new float[COUNT];
    final boolean[] tilesRadially = new boolean[COUNT];
    final double[] shearRates = new double[SHEAR_BUCKETS];

    private final int sourceCount;
    private final float sourceSize;
    private final float sourceHeight;
    private final float sourceInner;
    private final float sourceOuter;
    private final float sourceFarReach;

    private SoulUniformArray gridUniform;
    private SoulUniformArray infoUniform;
    private SoulUniformArray reachUniform;
    private SoulUniformArray tauUniform;
    private SoulUniformArray edgeUniform;

    private RingLodTiers(int count, float size, float height, float innerRad, float outerRad, float farReach) {
        sourceCount = count;
        sourceSize = size;
        sourceHeight = height;
        sourceInner = innerRad;
        sourceOuter = outerRad;
        sourceFarReach = farReach;
    }

    // geometric ladder from low to high with n steps
    private static float[] ladder(float low, float high, int steps) {
        float[] out = new float[steps];
        for (int i = 0; i < steps; i++) out[i] = low * (float) Math.pow(high / low, i / (double) (steps - 1));
        return out;
    }

    static RingLodTiers plan(int particleCount, float cubeSize, float ringHeight, float innerRad, float outerRad, float farReach) {
        RingLodTiers tiers = new RingLodTiers(particleCount, cubeSize, ringHeight, innerRad, outerRad, farReach);
        tiers.fill();
        return tiers;
    }

    boolean matches(int particleCount, float cubeSize, float ringHeight, float innerRad, float outerRad, float farReach) {
        return sourceCount == particleCount && sourceSize == cubeSize && sourceHeight == ringHeight
                && sourceInner == innerRad && sourceOuter == outerRad && sourceFarReach == farReach;
    }

    float fadeReach() {
        return reach[COUNT - 1];
    }

    float drawReach() {
        float tauTop = 0f;
        for (int tier = 0; tier < COUNT; tier++) tauTop = Math.max(tauTop, tau[tier]);
        float farthest = 0f;
        for (int tier = 0; tier < COUNT; tier++) {
            if (tau[tier] >= TIER_TAU_MIN_SHARE * tauTop) farthest = Math.max(farthest, reach[tier]);
        }
        return farthest;
    }

    float tauMax() {
        float top = 0f;
        for (int tier = 0; tier < COUNT; tier++) top = Math.max(top, tau[tier]);
        return top;
    }

    float tauSum() {
        float sum = 0f;
        for (int tier = 0; tier < COUNT; tier++) sum += tau[tier];
        return sum;
    }

    int totalInstances() {
        return firstInstance[COUNT];
    }

    private void fill() {
        float halfRing = (sourceOuter - sourceInner) * 0.5f;
        float midRadius = (sourceInner + sourceOuter) * 0.25f;
        int total = Math.max(Math.min(sourceCount, MAX_PARTICLES), COUNT * 2);

        float[] tauPerParticle = new float[COUNT];
        float[] perimeter = new float[COUNT];
        for (int tier = 0; tier < COUNT; tier++) {
            boolean biggestOnly = TIER_BIG[tier];
            edgeScale[tier] = SIZE_RATIO[tier];
            edgeBlocks[tier] = sourceSize * edgeScale[tier];
            float medianReach = REACH_PER_EDGE * edgeBlocks[tier] * RingParticleField.medianEdge(biggestOnly);
            float farTierReach = Math.min(sourceFarReach, REACH_PER_EDGE * sourceSize * RingParticleField.medianEdge(false));
            reach[tier] = Math.max(farTierReach * REACH_SHARE[tier], MIN_REACH);
            if (tier > 0) reach[tier] = Math.max(reach[tier], reach[tier - 1]);
            radialWindow[tier] = Math.max(Math.min(2f * reach[tier], halfRing), 1f);
            tangentWindow[tier] = 2f * reach[tier];
            tilesRadially[tier] = halfRing > 2f * reach[tier];

            perimeter[tier] = 8f * midRadius;
            float segments = Math.max(1f, Math.round(perimeter[tier] / tangentWindow[tier]));
            float windowArea = radialWindow[tier] * (perimeter[tier] / segments);
            float meanEdgeSq = RingParticleField.meanSquaredEdge(biggestOnly);
            tauPerParticle[tier] = MEAN_PROJECTED_AREA * meanEdgeSq * edgeBlocks[tier] * edgeBlocks[tier] / Math.max(windowArea, 1f);
        }

        float[] tauWeight = TAU_WEIGHT.clone();
        if (sourceSize < FAR_TIER_MIN_SIZE) tauWeight[COUNT - 1] = 0f;
        float weightSum = 0f;
        for (int tier = 0; tier < COUNT; tier++) weightSum += tauWeight[tier];
        float[] instancesWanted = new float[COUNT];
        float wantedTotal = 0f;
        for (int tier = 0; tier < COUNT; tier++) {
            instancesWanted[tier] = TARGET_TAU * tauWeight[tier] / weightSum / tauPerParticle[tier];
            wantedTotal += instancesWanted[tier];
        }
        float squeeze = Math.min(1f, total / Math.max(wantedTotal, 1f));

        int running = 0;
        for (int tier = 0; tier < COUNT; tier++) {
            int tierCount = Math.max(2, Math.round(instancesWanted[tier] * squeeze));
            int radialCount = Math.max(1, Math.min(tierCount, Math.round((float) Math.sqrt(tierCount * radialWindow[tier] / tangentWindow[tier]))));
            radialCells[tier] = radialCount;
            tangentCells[tier] = Math.max(1, tierCount / radialCount);
            firstInstance[tier] = running;
            running += radialCells[tier] * tangentCells[tier];
            tau[tier] = radialCells[tier] * tangentCells[tier] * tauPerParticle[tier];
        }
        firstInstance[COUNT] = running;

        double inSize = sourceInner * 0.5;
        double outSize = sourceOuter * 0.5;
        double midSize = (inSize + outSize) * 0.5;
        for (int shearBucket = 0; shearBucket < SHEAR_BUCKETS; shearBucket++) {
            double bucketRadius = Math.max(inSize + (shearBucket + 0.5) / SHEAR_BUCKETS * (outSize - inSize), 1.0);
            double speed = Math.max(SHEAR_MIN_SPEED, 1.0 + SHEAR_GAIN * (Math.sqrt(midSize / bucketRadius) - 1.0));
            // speed is blocks per second, the shader wants laps per second so divide by the radius again
            shearRates[shearBucket] = speed * (midSize / bucketRadius);
        }
    }

    SoulUniformArray gridUniform() {
        if (gridUniform == null) {
            List<Vector4f> rows = new ArrayList<>();
            for (int tier = 0; tier < COUNT; tier++) {
                rows.add(new Vector4f(radialCells[tier], tangentCells[tier], radialWindow[tier], tangentWindow[tier]));
            }
            gridUniform = new SoulUniformArray(SoulUniformType.VEC4, rows);
        }
        return gridUniform;
    }

    SoulUniformArray infoUniform() {
        if (infoUniform == null) {
            List<Vector4f> rows = new ArrayList<>();
            for (int tier = 0; tier < COUNT; tier++) {
                rows.add(new Vector4f(reach[tier], firstInstance[tier], edgeScale[tier], tilesRadially[tier] ? 1f : 0f));
            }
            infoUniform = new SoulUniformArray(SoulUniformType.VEC4, rows);
        }
        return infoUniform;
    }

    SoulUniformArray reachUniform() {
        if (reachUniform == null) {
            reachUniform = new SoulUniformArray(SoulUniformType.FLOAT, COUNT);
            for (int tier = 0; tier < COUNT; tier++) reachUniform.set(tier, reach[tier]);
        }
        return reachUniform;
    }

    SoulUniformArray edgeUniform() {
        if (edgeUniform == null) {
            edgeUniform = new SoulUniformArray(SoulUniformType.FLOAT, COUNT);
            for (int tier = 0; tier < COUNT; tier++) edgeUniform.set(tier, edgeBlocks[tier]);
        }
        return edgeUniform;
    }

    SoulUniformArray tauUniform() {
        if (tauUniform == null) {
            tauUniform = new SoulUniformArray(SoulUniformType.FLOAT, COUNT);
            for (int tier = 0; tier < COUNT; tier++) tauUniform.set(tier, tau[tier]);
        }
        return tauUniform;
    }
}
