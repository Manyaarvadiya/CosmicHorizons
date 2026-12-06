package net.distant.cosmos.core.client.render.universe.body.planet.layer.ring;
import net.soul.shade.api.uniform.SoulUniformArray;
import net.soul.shade.api.uniform.SoulUniformType;
import org.joml.Matrix3f;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

final class RingParticleField {

    private static final int PRESET_COUNT = 32;
    private static final double TWO_PI= Math.PI*2.0;
    private static final long PRESET_INTERVAL_NANOS = 33_000_000L;
    private static final long FIELD_SEED = 1337L;
    private static final float RATE_MIN = 0.12f;
    private static final float RATE_RANGE = 0.4f;

    // smallest edge as a fraction of Ring.particleSize, smaller shapes get scaled up
    // edges right now are about 0.0097 0.0198 0.0295 0.0396 0.0496. raise it for bigger small ones but keep it under PARTICLE_EDGE_SCALE (RingLayer)
    private static final float MIN_SHAPE_EDGE = 0.02f;
    // every shape has the same edge now, the only size steps left are the 3 tiers
    private static final float SHAPE_EDGE = 0.0361f;

    private static final float[][] SHAPES = {
            {0.007583f, 0.000199f, -0.006516f, -0.004916f,-0.006390f, -0.005916f, -0.004282f, 0.007690f, -0.004747f},
            {-0.011233f, 0.001062f, -0.016513f, 0.000597f,0.019972f, 0.000878f, 0.016537f, 0.000000f, -0.011249f},
            {0.029736f, 0.003332f, 0.002160f, 0.003971f, -0.024951f, -0.016177f, 0.000000f, 0.016321f, -0.025172f},
            {0.005424f, -0.039628f, -0.000443f, 0.020301f, 0.003162f, -0.034320f, 0.034036f, 0.004429f, 0.020541f},
            {0.003608f, 0.049179f, -0.008268f, 0.019671f, -0.009022f, -0.045074f, -0.045826f, 0.000000f, -0.019999f}
    };

    private final Matrix3f[] shapeMats = new Matrix3f[SHAPES.length];
    private final Matrix3f[] fixedRots = new Matrix3f[PRESET_COUNT];
    private final Vector3f[] presetAxes = new Vector3f[PRESET_COUNT];
    private final float[] presetRates = new float[PRESET_COUNT];
    private final float[] presetPhases = new float[PRESET_COUNT];
    private final List<Vector3f> presetList = new ArrayList<>(PRESET_COUNT * 3);
    private final Matrix3f rotTmp = new Matrix3f();
    private final Matrix3f mulA = new Matrix3f();
    private final Matrix3f mulB = new Matrix3f();

    private SoulUniformArray presetArray;
    private double tumbleTime;
    private long lastBankNanos;

    RingParticleField() {
        Random random = new Random(FIELD_SEED);
        for (int i = 0; i < SHAPES.length; i++){
            float[] shapeValues = SHAPES[i];
            Matrix3f shapeMatrix = new Matrix3f(shapeValues[0], shapeValues[1], shapeValues[2], shapeValues[3], shapeValues[4], shapeValues[5], shapeValues[6], shapeValues[7], shapeValues[8]);

            // shader takes the size from length(column 0) so same measure here
            float edge = (float) Math.sqrt(shapeValues[0] * shapeValues[0] + shapeValues[1] * shapeValues[1] + shapeValues[2] * shapeValues[2]);
            // if(edge > 0f && edge < MIN_SHAPE_EDGE){
            //     shapeMatrix.scale(MIN_SHAPE_EDGE / edge);
            // }
            if (edge > 0f) shapeMatrix.scale(SHAPE_EDGE / edge);
            shapeMats[i] = shapeMatrix;
        }
        for (int i=0; i < PRESET_COUNT; i++) {
            // normalised gaussians spread evenly over a sphere, random xyz clumps in the corners (read that on a gamedev blog)
            presetAxes[i] = new Vector3f((float) random.nextGaussian(), (float)random.nextGaussian(), (float) random.nextGaussian()).normalize();
            presetRates[i] = (RATE_MIN + random.nextFloat()*RATE_RANGE) * (random.nextBoolean() ? 1f : -1f);
            presetPhases[i] = random.nextFloat() * (float) TWO_PI;
            Vector3f axis = new Vector3f((float) random.nextGaussian(), (float)random.nextGaussian(), (float) random.nextGaussian()).normalize();
            fixedRots[i] = new Matrix3f().rotation(random.nextFloat() * (float) TWO_PI, axis.x, axis.y, axis.z);
        }
        for (int i= 0; i < PRESET_COUNT*3; i++) presetList.add(new Vector3f());
    }

    // mean of edge^2 over the shapes a tier uses (tiers below the outermost use all of them, the outermost only the 3 biggest)
    static float meanSquaredEdge(boolean biggestOnly) {
        return SHAPE_EDGE * SHAPE_EDGE;
    }

    static float medianEdge(boolean biggestOnly) {
        return SHAPE_EDGE;
    }

    SoulUniformArray presets() {
        update();
        return presetArray;
    }

    private void update() {
        long now = System.nanoTime();
        if (presetArray != null && now - lastBankNanos < PRESET_INTERVAL_NANOS) return;
        double dt = lastBankNanos == 0L ? 0.0 : Math.min((now-lastBankNanos) * 1.0e-9, 0.1);
        lastBankNanos = now;
        // wraps at 1000 turns
        tumbleTime = (tumbleTime + dt) % (TWO_PI * 1000.0);

        for (int i = 0; i < PRESET_COUNT; i++) {
            float angle = (float) ((tumbleTime * presetRates[i]) % TWO_PI) + presetPhases[i];
            Vector3f axis = presetAxes[i];
            rotTmp.rotation(angle, axis.x, axis.y, axis.z);
            rotTmp.mul(fixedRots[i], mulA).mul(shapeMats[i % SHAPES.length], mulB);
            // 3 columns per preset, flat list
            mulB.getColumn(0, presetList.get(i * 3));
            mulB.getColumn(1, presetList.get(i * 3 + 1));
            mulB.getColumn(2, presetList.get(i*3+2));
        }
        // rebuilt every update but its only every 33 ms so whatever
        presetArray = new SoulUniformArray(SoulUniformType.VEC3, presetList);
    }
}
