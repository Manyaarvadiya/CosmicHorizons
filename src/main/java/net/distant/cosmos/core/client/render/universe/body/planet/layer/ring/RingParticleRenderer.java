package net.distant.cosmos.core.client.render.universe.body.planet.layer.ring;

import net.distant.cosmos.api.universe.data.object.Ring;
import net.distant.cosmos.api.universe.registry.CosmosShape;
import net.distant.cosmos.api.universe.registry.shader.CosmosShader;
import net.distant.cosmos.api.universe.registry.shader.CosmosShaderManager;
import net.distant.cosmos.api.universe.render.RenderData;
import net.distant.cosmos.core.client.render.universe.math.ViewSpace;
import net.distant.cosmos.core.client.render.universe.sampler.SamplerMode;
import net.soul.shade.api.render.soul.SoulRenderer;
import net.soul.shade.api.sampler.SoulSampler;
import net.soul.shade.api.sampler.SoulSamplerMap;
import net.soul.shade.api.shard.Shard;
import net.soul.shade.api.state.SoulBlendMode;
import net.soul.shade.api.uniform.SoulUniformArray;
import net.soul.shade.api.uniform.SoulUniformMap;
import net.soul.shade.api.uniform.SoulUniformType;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.joml.Vector4f;

final class RingParticleRenderer {
    // keep both in sync with ring/lod.glsl
    static final float VERTICAL_STRETCH = 1.0f;

    static final float HORIZONTAL_STRETCH = 1.0f;

    private static final float PARTICLE_AMBIENT_STRENGTH = 0.07f; // same as the disc, the cube shading in particle.fsh is normalised to the disc

    private static final float ORBIT_RATE = 1.0f/30000.0f; // radians per tick, the phase itself runs 0..1

    private static final double MAX_STEP_SECONDS = 0.1;

    private static final double TICKS_PER_SECOND = 20.0;
    private static final double TWO_PI = Math.PI * 2.0;

    // one full loop of the dust wander, shader only takes whole multiples so it doesnt jump
    private static final double DRIFT_LOOP_SECONDS = 60.0;

    // tier turns on a bit before the camera is in its reach
    private static final float TIER_ACTIVE_MARGIN = 1.05f;

    private final Shard shard = new Shard();
    private final RingParticleField field = new RingParticleField();

    private final Vector3f lightView = new Vector3f();
    private final Vector4f lightView4 = new Vector4f();
    private final Vector3f ringNormal = new Vector3f();
    private final Vector3f ringAxisX = new Vector3f();
    private final Vector3f ringAxisZ = new Vector3f();
    private final Matrix4f ringRotTmp=new Matrix4f();
    private final Matrix4f localViewTmp=new Matrix4f();
    private final Vector3f cameraLocalTmp = new Vector3f();
    private final Vector3f orbitTmp = new Vector3f();
    private final SoulUniformArray shearPhases = new SoulUniformArray(SoulUniformType.FLOAT, RingLodTiers.SHEAR_BUCKETS);

    RingParticleRenderer() {
        shard.setName("ring_particle")
                .setCull(false)
                .setDepthMask(true)
                .setDepthTest(true)
                .setBlend(false)
                .setBlendMode(SoulBlendMode.DEFAULT);
    }

    void render(RingState ringState,
                Ring ring,
                RenderData frameData,
                Vector3f planetPosition,
                Matrix4f modelMat,
                Matrix4f planetInvMat,
                Vector3f lightCamRel,
                Vector3f lightColor,
                float innerRad,
                float outerRad,
                RingLodTiers tiers,
                float presence,
                RingShape shape,
                boolean warmingUp) {
        Matrix4f viewMat = frameData.viewMatNoTranslation;
        Matrix4f projMat=frameData.projMat;

        CosmosShape.PARTICLE.bind(shard);
        shard.setShader(CosmosShaderManager.get(CosmosShader.RING_PARTICLE, frameData.namespace));

        if (ringState.particleSamplers == null || ringState.particleTextureUsed != ring.texture || ringState.particleAlbedoUsed != ring.particleTexture) {
            SoulSamplerMap samplers = new SoulSamplerMap();
            if (ring.texture != null) samplers.set("Ring", SamplerMode.MIPMAPPED.apply(new SoulSampler(ring.texture))); // mipmapped, particle.vsh reads the mean alpha from the top mip
            if (ring.particleTexture != null) samplers.set("Albedo", SamplerMode.MIPMAPPED.apply(new SoulSampler(ring.particleTexture)));
            ringState.particleSamplers = samplers;
            ringState.particleTextureUsed= ring.texture;

            ringState.particleAlbedoUsed= ring.particleTexture;
        }

        ViewSpace.toViewSpace(lightCamRel, viewMat, lightView4, lightView);

        ringNormal.set(0f, 1f, 0f);
        modelMat.transformDirection(ringNormal);
        ringAxisX.set(1f, 0f, 0f);
        modelMat.transformDirection(ringAxisX);
        ringAxisZ.set(0f, 0f, 1f);
        modelMat.transformDirection(ringAxisZ);

        double camToPlanetX = frameData.cameraPositionD.x() - (double) planetPosition.x();
        double camToPlanetY = frameData.cameraPositionD.y() - (double) planetPosition.y();
        double camToPlanetZ = frameData.cameraPositionD.z() - (double)planetPosition.z();
        double ringLocalX = camToPlanetX * ringAxisX.x + camToPlanetY * ringAxisX.y + camToPlanetZ * ringAxisX.z;
        double ringLocalY = camToPlanetX * ringNormal.x + camToPlanetY * ringNormal.y + camToPlanetZ * ringNormal.z;

        double ringLocalZ = camToPlanetX * ringAxisZ.x + camToPlanetY * ringAxisZ.y + camToPlanetZ * ringAxisZ.z;

        long nowNanos = System.nanoTime();
        double stepSeconds = ringState.lastNanos == 0L ? 0.0 : Math.min((nowNanos - ringState.lastNanos) * 1.0e-9, MAX_STEP_SECONDS);
        ringState.lastNanos = nowNanos;

        double lapsThisStep = stepSeconds * TICKS_PER_SECOND * ORBIT_RATE / TWO_PI;
        ringState.orbitTurns = (ringState.orbitTurns + lapsThisStep) % 1.0e7;
        ringState.phase = ringState.orbitTurns % 1.0;
        ringState.driftSeconds = (ringState.driftSeconds + stepSeconds) % DRIFT_LOOP_SECONDS;

        double camSquarePos = squareFraction(ringLocalX, ringLocalZ);
        // the square ring is a power 32 superellipse (see super32ellipsoidSDF), its radius is not the max(x, z) of the corners
        // double radialCam = shape.isRound() ? Math.sqrt(localX * localX + localZ * localZ) : Math.max(Math.abs(localX), Math.abs(localZ));
        double radialCam = shape.isRound() ? Math.sqrt(ringLocalX * ringLocalX + ringLocalZ * ringLocalZ) : superellipseRadius(ringLocalX, ringLocalZ);

        // small to big and bigger reaches farther, so idle ones are the first few
        int firstActiveTier = RingLodTiers.COUNT;
        for (int tierIndex = 0; tierIndex < RingLodTiers.COUNT; tierIndex++) {
            float reachMargin = tiers.reach[tierIndex] * TIER_ACTIVE_MARGIN;
            boolean tierActive = Math.abs(ringLocalY) <= reachMargin / VERTICAL_STRETCH + ring.particleHeight * RingLodTiers.HALO_REACH + 1.0f
                    && radialCam <= outerRad * 0.5f + reachMargin / HORIZONTAL_STRETCH
                    && radialCam >= innerRad * 0.5f - reachMargin / HORIZONTAL_STRETCH;
            if (tierActive) {
                firstActiveTier = tierIndex;
                break;
            }
        }
        int firstInstance = tiers.firstInstance[Math.min(firstActiveTier, RingLodTiers.COUNT)];
        int instances = tiers.totalInstances() - firstInstance;

        // warm draw, one instance only
        if(warmingUp) {
            firstInstance = 0;
            instances = 1;
        }
        if (instances <= 0) return;

        for (int bucket = 0; bucket < RingLodTiers.SHEAR_BUCKETS; bucket++) {
            shearPhases.set(bucket, (float) ((ringState.orbitTurns * tiers.shearRates[bucket]) % 1.0));
        }
        float driftAngle = (float) (ringState.driftSeconds / DRIFT_LOOP_SECONDS * TWO_PI);

        ringRotTmp.identity().set3x3(modelMat);
        localViewTmp.set(viewMat).mul(ringRotTmp);

        SoulUniformMap uniforms = ringState.particleUniforms;

        if (uniforms == null) {
            uniforms = new SoulUniformMap();
            ringState.particleUniforms = uniforms;
        }

        uniforms.setVec3Array("RingPresets", field.presets());
        uniforms.setVec3("CameraLocal", cameraLocalTmp.set((float) ringLocalX, (float)ringLocalY, (float) ringLocalZ));
        uniforms.setVec3("OrbitState", orbitTmp.set((float) camSquarePos, driftAngle, warmingUp ? 0f : presence));
        uniforms.setVec3("LightPosition", lightCamRel);
        uniforms.setVec3("LightPositionView", lightView);
        uniforms.setVec3("LightColor", lightColor);
        uniforms.setMat4("PlanetInvModelMat", planetInvMat);
        uniforms.setMat4("LocalViewMat", localViewTmp);
        uniforms.setFloat("InstanceBase",firstInstance);
        uniforms.setFloat("AmbientStrength", PARTICLE_AMBIENT_STRENGTH);

        uniforms.setFloat("RingHeight", ring.particleHeight);
        uniforms.setFloat("InScale", innerRad);
        uniforms.setFloat("OutScale", outerRad);
        uniforms.setFloat("CubeSize", warmingUp ? 0f : ring.particleSize);
        uniforms.setVec4Array("TierGrid", tiers.gridUniform());
        uniforms.setVec4Array("TierInfo", tiers.infoUniform());
        uniforms.setFloatArray("ShearPhases", shearPhases);

        shard.setSamplerMap(ringState.particleSamplers);
        shard.setUniformMap(uniforms);
        shard.setModel(modelMat);
        shard.setView(viewMat);
        shard.setProjection(projMat);
        SoulRenderer.renderInstanced(shard, instances);
    }

    // p norm with p = 32, same as super32ellipsoidSDF in the shaders
    static double superellipseRadius(double planeX, double planeZ) {
        double absPlaneX = Math.abs(planeX);
        double absPlaneZ = Math.abs(planeZ);
        double longSide = Math.max(absPlaneX, absPlaneZ);
        if (longSide < 1.0e-9) return 0.0;
        double edgeRatio = Math.min(absPlaneX, absPlaneZ) / longSide;
        return longSide * Math.pow(1.0 + Math.pow(edgeRatio, 32.0), 1.0 / 32.0);
    }

    private static double squareFraction(double planeX, double planeZ) {
        double absPlaneX = Math.abs(planeX);
        double absPlaneZ = Math.abs(planeZ);
        double maxAbs = Math.max(Math.max(absPlaneX, absPlaneZ), 1.0e-9);
        double normX = planeX / maxAbs;
        double normZ = planeZ / maxAbs;
        double perimeterPos;
        if (absPlaneZ >= absPlaneX) {
            perimeterPos= planeZ > 0.0 ? normX + 1.0 : 5.0 - normX;
        } else {
            perimeterPos = planeX > 0.0 ? 3.0 - normZ : normZ + 7.0;
        }
        // walks round a square outline, 0..1
        return perimeterPos / 8.0;
    }
}
