package net.distant.cosmos.core.client.render.weather.aurora;

import net.distant.cosmos.core.weather.WeatherMath;
import static net.distant.cosmos.core.weather.WeatherMath.TAU;
import net.distant.cosmos.CosmosMod;
import net.distant.cosmos.api.universe.data.weather.Aurora;
import net.distant.cosmos.api.universe.registry.CosmosShape;
import net.distant.cosmos.api.universe.registry.shader.CosmosShader;
import net.distant.cosmos.api.universe.render.RenderData;
import net.distant.cosmos.core.client.render.weather.WeatherSettings;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.soul.shade.api.render.soul.SoulRenderer;
import net.soul.shade.api.shard.Shard;
import net.soul.shade.api.state.SoulBlendMode;
import net.soul.shade.api.storage.shader.core.SoulShaderStorage;
import net.soul.shade.api.uniform.SoulUniformMap;
import net.soul.shade.impl.client.render.bloom.SoulBloomRenderer;
import org.joml.FrustumIntersection;
import org.joml.Matrix4f;
import org.joml.Vector2f;
import org.joml.Vector3f;

public class AuroraRenderer {

    public static final float HEADING_A = 0.6f;
    public static final float HEADING_B = 1.8f;

    // pillar budget. the curtain is drawn as instanced pillars, PILLAR_SPACING blocks apart,
    // clamped between MIN_ and MAX_PILLARS so far away ones dont eat the gpu. COUNT_* is the
    // curtain count per graphics quality
    private static final float MAX_FAR = 3500f;
    private static final float FAR_MARGIN = 0.95f;
    private static final float MAX_ALTITUDE = 600f;
    private static final float ALTITUDE_PER_FAR = 0.28f;
    private static final float PILLAR_SPACING = 32f;
    private static final int MIN_PILLARS =48;
    private static final int MAX_PILLARS = 140;
    private static final float MIN_BRIGHTNESS = 0.004f;

    private static final int COUNT_HIGH = 8;
    private static final int COUNT_MEDIUM = 6;
    private static final int COUNT_LOW = 4;

    private final Shard auroraShard = new Shard();
    private final Curtain[] curtains = new Curtain[COUNT_HIGH];

    private final Matrix4f modelMat = new Matrix4f();
    private final Matrix4f clip = new Matrix4f();
    private final FrustumIntersection frustum=new FrustumIntersection();
    private final Vector3f fieldParams = new Vector3f();
    private final Vector2f sizeParams = new Vector2f();
    private final Vector2f fadeRange =new Vector2f();
    private final Vector2f rayPhase = new Vector2f();
    private final Vector3f wavePhase = new Vector3f();
    private final Vector2f tipPhase = new Vector2f();
    private final Vector2f liftPhase= new Vector2f();
    private final Vector3f curtainShape = new Vector3f();
    private final Vector3f curtainPlace = new Vector3f();
    private final Vector3f curtainAxis = new Vector3f();
    private final Vector3f curtainWave = new Vector3f();
    private final Vector3f curtainPhaseA=new Vector3f();
    private final Vector3f curtainPhaseB = new Vector3f();
    private final Vector3f curtainPhaseC = new Vector3f();
    private final Vector3f curtainPulse = new Vector3f();
    private final SoulUniformMap uniforms=new SoulUniformMap();

    private Aurora bound;
    private float reach;
    private int pillars;
    private float waveK;
    private float sizeX;
    private float thickness;
    private float altitude;
    private float fadeEnd;
    private float pulsePhase;

    public AuroraRenderer() {
        auroraShard.setName("aurora")
                .setCull(true)
                .setDepthMask(false)
                .setDepthTest(false)
                .setBlend(true)
                .setBlendMode(SoulBlendMode.ADD);

        for (int i = 0; i < COUNT_HIGH; i++){
            curtains[i] = new Curtain(i);
        }
    }

    public boolean enabled(){
        return WeatherSettings.aurora();
    }

    // same pulse phase the curtains use, for whoever wants to glow in sync
    public float glowPhase(RenderData renderData){
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level == null) return 0f;
        return phase(drift(seconds(minecraft, renderData)), 0.040);
    }

    public void render(Aurora aurora, float blend, RenderData renderData) {
        if (blend <= 0f) return;


        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level == null) return;

        int curtainCount = resolveCurtainCount(WeatherSettings.auroraCount());
        // system.out.println("aurora curtains " + count);
        double seconds = drift(seconds(minecraft, renderData));

        fadeEnd = Math.min(farPlane(renderData), MAX_FAR) * FAR_MARGIN;
        altitude = Math.min(MAX_ALTITUDE,fadeEnd*ALTITUDE_PER_FAR);
        reach = (float) Math.sqrt(Math.max(fadeEnd * fadeEnd - altitude * altitude, 40000f));
        pillars = Math.max(MIN_PILLARS, Math.min(MAX_PILLARS, (int) Math.ceil(reach * 2f / PILLAR_SPACING)));
        waveK = Mth.TWO_PI / reach;
        sizeX = altitude * 0.6f;
        thickness = altitude*0.06f;

        wavePhase.set(phase(seconds, 0.010), phase(seconds, 0.014), phase(seconds, 0.018));
        tipPhase.set(phase(seconds, 0.020), phase(seconds, 0.028));
        liftPhase.set(phase(seconds, 0.028), phase(seconds, 0.044));
        pulsePhase=phase(seconds, 0.040);

        clip.set(renderData.projMat).mul(renderData.viewMatNoTranslation);
        frustum.set(clip);
        boolean visible = false;

        for (int i = 0; i < curtainCount; i++) {
            Curtain curtain = curtains[i];
            curtain.prepare();
            visible |= curtain.fit();
        }

        // visible = true;  // forces the draw when testing the culling
        if(!visible) return;

        bind(aurora);

        uniforms.setFloat("Blend",blend);
        uniforms.setVec3("Field", fieldParams.set(reach, pillars, waveK));
        uniforms.setVec2("Size", sizeParams.set(sizeX, thickness));
        uniforms.setVec2("FadeRange", fadeRange.set(fadeEnd * 0.35f, fadeEnd));
        uniforms.setFloat("Altitude", altitude);
        uniforms.setVec2("RayPhase", rayPhase.set(phase(seconds, 0.070), phase(seconds, 0.100)));
        uniforms.setFloat("CellPhase", phase(seconds, 0.090));

        modelMat.translation(0f, altitude, 0f);
        CosmosShape.INVERTED_CUBE.bind(auroraShard);
        auroraShard.setShader(SoulShaderStorage.getShader(CosmosMod.MODID, CosmosShader.AURORA.path()));
        auroraShard.setModel(modelMat);
        auroraShard.setView(renderData.viewMatNoTranslation);
        auroraShard.setProjection(renderData.projMat);
        auroraShard.setUniformMap(uniforms);

        // one instance per pillar, only the visible slice of each curtain is drawn
        for(int i = 0; i < curtainCount; i++) {
            Curtain curtain =curtains[i];
            if (curtain.count <= 0) continue;
            curtain.upload();
            SoulRenderer.renderInstanced(auroraShard, curtain.count);
        }

        SoulBloomRenderer.bind();
    }

    private void bind(Aurora aurora) {
        if (bound == aurora) return;

        uniforms.setVec3("TopColor", aurora.top);
        uniforms.setVec3("UpperColor", aurora.upper);
        uniforms.setVec3("MidColor", aurora.mid);
        uniforms.setVec3("BottomColor", aurora.bottom);
        uniforms.setFloat("Gradient", aurora.gradient);
        bound = aurora;
    }

    private static double seconds(Minecraft minecraft, RenderData renderData) {
        return (minecraft.level.getGameTime() + (double)renderData.partialTick) / 20.0;
    }

    private static double drift(double seconds){
        return seconds + 8.0*Math.sin(seconds * 0.04);
    }

    private static float phase(double seconds, double speed) {
        return (float) ((seconds * speed) % TAU);
    }

    // the far plane isnt stored anywhere so get it back out of the projection
    private static float farPlane(RenderData renderData) {
        float farPlaneDistance = renderData.projMat.m32() / (renderData.projMat.m22() + 1f);
        return Float.isFinite(farPlaneDistance) && farPlaneDistance > 0f ? farPlaneDistance : MAX_FAR;
    }

    private static int resolveCurtainCount(String qualitySetting) {
        if (qualitySetting == null) return COUNT_HIGH;

        return switch (qualitySetting) {
            case "Medium" -> COUNT_MEDIUM;
            case "Low" -> COUNT_LOW;
            default -> COUNT_HIGH;
        };
    }

    // cheap int hash so the curtains look the same every launch
    private static float hash(int seed) {
        seed = (seed << 13) ^ seed;
        seed = seed * (seed * seed * 15731 + 789221) + 1376312589;
        return (seed & 0x7fffffff) / (float) 0x7fffffff;
    }

    private final class Curtain {

        final float cos;
        final float sin;
        final float offset;
        final float center;
        final float span;
        final float bend;
        final float amp;
        final float freq;
        final float speed;
        final float height;
        final float lift;
        final float seed;
        final float tilt;
        final float phase;

        float centerBlocks;
        float spanBlocks;
        float offsetBlocks;
        float heightBlocks;
        float liftBlocks;
        float curtainK;
        float slopeGain;
        float alongBias;
        float extraBase;
        float activity;
        float phaseA1;
        float phaseA2;
        float phaseA3;
        float phaseB1;
        float phaseB2;
        float phaseB3;
        float phaseC1;
        float phaseC2;
        float phaseC3;
        int first;
        int count;

        Curtain(int curtainId) {
            // 16 hash slots per curtain, only 10 used so far
            int hashBase = curtainId*16;
            float headingRoll = hash(hashBase);
            float offsetRoll = hash(hashBase + 1);
            float centerRoll = hash(hashBase+2);
            float spanRoll = hash(hashBase + 3);
            float bendRoll = hash(hashBase + 4);
            float ampRoll = hash(hashBase + 5);
            float freqRoll = hash(hashBase+6);
            float speedRoll = hash(hashBase + 7);
            float heightRoll = hash(hashBase + 8);
            float liftRoll = hash(hashBase + 9);

            boolean lead = curtainId < 2;
            float heading = curtainId == 0 ? HEADING_A : (curtainId == 1 ? HEADING_B : HEADING_A + (headingRoll - 0.5f) * 1.8f);
            this.cos = (float) Math.cos(heading);
            this.sin = (float) Math.sin(heading);
            this.offset = (offsetRoll - 0.5f) * (lead ? 0.3f : 1.5f);
            this.center = (centerRoll-0.5f) * (lead ? 0.2f : 0.6f);
            this.span = lead ? 0.75f + 0.15f * spanRoll : 0.4f + 0.5f * spanRoll;
            this.bend = (bendRoll - 0.5f) * 0.6f;
            this.amp = 0.6f + 0.5f*ampRoll;
            this.freq = 0.7f + 0.4f * freqRoll;
            this.speed = 1f + (float) Math.floor(speedRoll * 1.99f);
            this.height = 0.6f+0.7f * heightRoll;
            this.lift=(liftRoll - 0.5f) * 0.5f;
            this.seed=headingRoll * Mth.TWO_PI;
            this.tilt = spanRoll;
            this.phase = liftRoll;
        }

        void prepare() {
            centerBlocks = center * reach;
            spanBlocks = span*reach;
            offsetBlocks = offset * reach;
            heightBlocks = height*sizeX;
            liftBlocks = lift * sizeX;
            curtainK = waveK * freq;
            slopeGain= amp*freq*Mth.TWO_PI;
            alongBias = seed*37f;
            extraBase = (tilt - 0.5f) * 0.3f;
            activity = 0.65f + 0.35f * (float) Math.sin(pulsePhase + phase * Mth.TWO_PI);
            phaseA1 = wavePhase.x*speed + seed;
            phaseA2 = wavePhase.y * speed + seed * 1.7f;
            phaseA3 = wavePhase.z * speed + seed * 2.3f;
            phaseB1 = liftPhase.x * speed + seed * 1.5f;
            phaseB2 = -liftPhase.y*speed+seed * 2.5f;
            phaseB3 = pulsePhase * speed + seed * 2f;
            phaseC1 = tipPhase.x + seed * 3f;
            phaseC2=-tipPhase.y+seed;
            phaseC3 = pulsePhase + seed;
        }

        // first and last pillar inside the frustum, everything between gets drawn
        boolean fit(){
            float spacing = 2f * spanBlocks / pillars;
            float halfLen = 0.5f * 1.7f*2.2f*spacing;
            float halfHt = heightBlocks * 0.5f;
            float radius = (float) Math.sqrt(halfLen * halfLen + halfHt * halfHt + thickness * thickness);
            float limit = fadeEnd + heightBlocks + spacing * 2f;
            int low = -1;
            int high = -1;

            for (int i=0; i < pillars; i++) {
                if (!visible(i, radius, limit)) continue;
                if (low < 0) low = i;
                high = i;
            }


            if(low < 0) {
                count=0;
                return false;
            }

            first = low;
            count= high - low + 1;
            return true;
        }

        void upload() {
            uniforms.setVec3("CurtainShape", curtainShape.set(centerBlocks, spanBlocks, bend));
            uniforms.setVec3("CurtainPlace", curtainPlace.set(offsetBlocks, heightBlocks, liftBlocks));
            uniforms.setVec3("CurtainAxis", curtainAxis.set(cos, sin, amp));
            uniforms.setVec3("CurtainWave", curtainWave.set(curtainK, slopeGain, alongBias));
            uniforms.setVec3("CurtainPhaseA", curtainPhaseA.set(phaseA1, phaseA2, phaseA3));
            uniforms.setVec3("CurtainPhaseB", curtainPhaseB.set(phaseB1, phaseB2, phaseB3));
            uniforms.setVec3("CurtainPhaseC", curtainPhaseC.set(phaseC1, phaseC2, phaseC3));
            uniforms.setVec3("CurtainPulse", curtainPulse.set(activity, first, extraBase));
        }
        private boolean visible(int index, float radius, float limit) {
            float across = ((index+0.5f) / pillars) * 2f-1f;
            float edgeT = Mth.clamp((Math.abs(across) - 0.45f) / 0.55f, 0f, 1f);
            float env = 1f - WeatherMath.smoothstep(edgeT);
            if (env * activity < MIN_BRIGHTNESS) return false;

            float alongPos = centerBlocks + across*spanBlocks;
            float spanFrac = across * spanBlocks / reach;
            float sway = (bend * spanFrac * spanFrac+amp * (Mth.sin(alongPos * curtainK * 0.8f + phaseA1)*0.14f + Mth.sin(alongPos*curtainK * 1.7f+phaseA2)*0.045f + Mth.sin(alongPos * curtainK*3.3f + phaseA3) * 0.012f)) * reach;
            float rise = (Mth.sin(alongPos * curtainK * 1.3f + phaseB1) * 0.20f + Mth.sin(alongPos * curtainK * 2.9f + phaseB2)*0.08f) * sizeX;

            float lateral = offsetBlocks + sway;
            float pillarX = cos * alongPos - sin * lateral;
            float pillarY = altitude + liftBlocks + rise;
            float pillarZ = sin*alongPos + cos * lateral;
            if (pillarX * pillarX + pillarY*pillarY + pillarZ * pillarZ > limit * limit) return false;
            return frustum.testSphere(pillarX,pillarY, pillarZ, radius);
        }
    }
}