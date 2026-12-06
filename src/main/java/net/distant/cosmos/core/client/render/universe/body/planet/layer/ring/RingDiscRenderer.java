package net.distant.cosmos.core.client.render.universe.body.planet.layer.ring;

import net.distant.cosmos.api.universe.collision.CosmosCollision;
import net.distant.cosmos.api.universe.data.object.Ring;
import net.distant.cosmos.api.universe.registry.CosmosShape;
import net.distant.cosmos.api.universe.registry.shader.CosmosShader;
import net.distant.cosmos.api.universe.registry.shader.CosmosShaderManager;
import net.distant.cosmos.api.universe.render.RenderData;
import net.distant.cosmos.core.client.render.universe.body.planet.layer.surface.SurfaceLayer;
import net.distant.cosmos.core.client.render.universe.gl.PolygonOffset;
import net.distant.cosmos.core.client.render.universe.sampler.SamplerMode;
import net.soul.shade.api.sampler.SoulSampler;
import net.soul.shade.api.sampler.SoulSamplerMap;
import net.soul.shade.api.shard.Shard;
import net.soul.shade.api.state.SoulBlendMode;
import net.soul.shade.api.uniform.SoulUniformArray;
import net.soul.shade.api.uniform.SoulUniformMap;
import net.soul.shade.api.uniform.SoulUniformType;
import org.joml.Matrix4f;
import org.joml.Vector3f;

final class RingDiscRenderer {

    private static final float DISC_AMBIENT_STRENGTH=0.07f;
    private static final float DISC_SHADOW_INTENSITY= 0.2f;
    private static final float SKY_SHADOW_INTENSITY = 0.0f;
    private static final float SPECULAR_STRENGTH = 1.35f;
    private static final float SHININESS=160.0f;
    private static final Vector3f ORIGIN = new Vector3f(0f, 0f, 0f);

    private final Shard shard = new Shard();
    private static final SoulUniformArray ZERO_TIERS = new SoulUniformArray(SoulUniformType.FLOAT, RingLodTiers.COUNT);

    private final Matrix4f invTmp = new Matrix4f();
    private final Vector3f camLocal = new Vector3f();

    RingDiscRenderer() {
        shard.setName("ring")
                .setCull(true)
                .setDepthMask(true)
                .setDepthTest(true)
                .setBlend(true)
                .setBlendMode(SoulBlendMode.DEFAULT);
    }

    void render(RingState ringState,
                Ring ring,
                RenderData frameData,
                Matrix4f ringModel,
                Matrix4f planetInv,
                Vector3f lightCamRel,
                Vector3f lightColor,
                float innerRadius,
                float outerRad,
                RingLodTiers tiers,
                float cameraDistSq,
                float doubleCullRad,
                float presence,
                boolean skyPass,
                boolean warmingUp) {
        Matrix4f viewMat = frameData.viewMatNoTranslation;
        Matrix4f projMat = frameData.projMat;
        CosmosShape.RING.bind(shard, CosmosCollision.ringShapeNamespace(frameData.namespace));
        shard.setShader(CosmosShaderManager.get(CosmosShader.RING_FLAT, frameData.namespace));

        if(ringState.discSamplers == null || ringState.discTextureUsed != ring.texture) {
            SoulSamplerMap samplers = new SoulSamplerMap();

            if (ring.texture != null) samplers.set("Ring", SamplerMode.MIPMAPPED.apply(new SoulSampler(ring.texture)));
            ringState.discSamplers = samplers;
            ringState.discTextureUsed= ring.texture;
        }
        double outerRadiusD = outerRad;
        float innerRatio = (float) (innerRadius / outerRadiusD);
        float widthRatio = (float)((outerRadiusD - innerRadius) / outerRadiusD);

        invTmp.set(ringModel).invert()
                .transformPosition(camLocal.set(0f, 0f, 0f));
        // camera in ring local space, divided so the outer edge is 1
        camLocal.div(outerRad);

        // real height over the plane, not the pulled in one, flat.fsh needs it for the dust column
        float cameraHeightBlocks = Math.abs(camLocal.y) * outerRad;

        // camera y pulled in by half the particle slab
        if (!skyPass && ring.particleCount > 0 && ring.particleSize > 0f) {
            float camHeight = camLocal.y;
            float halfSlab = ring.particleHeight * 0.5f / outerRad;
            camLocal.y= Math.signum(camHeight) * Math.max(Math.abs(camHeight) - halfSlab, 0f);
        }

        SoulUniformMap uniforms = ringState.discUniforms;
        if(uniforms == null) {
            uniforms = new SoulUniformMap();
            uniforms.setVec3("CameraPosition", ORIGIN);
            ringState.discUniforms = uniforms;
        }
        uniforms.setVec3("CameraLocal", camLocal);
        uniforms.setVec3("LightPosition", lightCamRel);
        uniforms.setVec3("LightColor", lightColor);
        uniforms.setMat4("PlanetInvModelMat", planetInv);
        uniforms.setFloat("AmbientStrength", skyPass ? SurfaceLayer.SKY_AMBIENT_STRENGTH : DISC_AMBIENT_STRENGTH);
        uniforms.setFloat("SpecularStrength",SPECULAR_STRENGTH);
        uniforms.setFloat("Shininess", SHININESS);
        uniforms.setFloat("ShadowIntensity", skyPass ? SKY_SHADOW_INTENSITY : DISC_SHADOW_INTENSITY);
        uniforms.setFloat("InScale", innerRadius);
        uniforms.setFloat("OutScale", outerRad);
        uniforms.setFloat("InRatio", innerRatio);
        uniforms.setFloat("RingWidthRatio", widthRatio);
        // disc shader reads the same tiers as the particles
        boolean hasTiers = tiers != null && !skyPass;
        uniforms.setFloatArray("RingTierReach", hasTiers ? tiers.reachUniform() : ZERO_TIERS);
        uniforms.setFloatArray("RingTierTau", hasTiers ? tiers.tauUniform() : ZERO_TIERS);
        uniforms.setFloatArray("RingTierEdge", hasTiers ? tiers.edgeUniform() : ZERO_TIERS);
        uniforms.setFloat("RingProjScale", projMat.m11());
        uniforms.setFloat("RingHeight", ring.particleHeight);
        uniforms.setFloat("RingPresence", hasTiers ? presence : 0f);
        uniforms.setFloat("RingCameraHeight", cameraHeightBlocks);
        uniforms.setFloat("RingOuterReach", hasTiers ? tiers.fadeReach() : 0f);
        uniforms.setFloat("RingTauMax", hasTiers ? tiers.tauMax() : 0f);
        uniforms.setFloat("RingTauSum", hasTiers ? tiers.tauSum() : 0f);
        // both squared
        uniforms.setFloat("NeedsOcclusion", cameraDistSq > doubleCullRad*doubleCullRad ? 1.0f : 0.0f);

        shard.setSamplerMap(ringState.discSamplers);
        shard.setUniformMap(uniforms);
        if (warmingUp) ringModel.scale(0f);
        shard.setModel(ringModel);
        shard.setView(viewMat);
        shard.setProjection(projMat);

        PolygonOffset.render(shard, -1.0F, -1.0F);
    }
}
