package net.distant.cosmos.core.client.render.universe.body.planet.layer.surface;


import net.distant.cosmos.api.universe.data.Model;
import net.distant.cosmos.api.universe.data.object.Planet;
import net.distant.cosmos.api.universe.data.object.TextureSlots;
import net.distant.cosmos.api.universe.registry.shader.CosmosShaderManager;
import net.distant.cosmos.api.universe.registry.shader.ShaderSelector;
import net.distant.cosmos.api.universe.render.RenderData;
import net.distant.cosmos.api.universe.render.lod.DetailTier;
import net.distant.cosmos.core.client.render.universe.body.light.BodyLight;
import net.distant.cosmos.core.client.render.universe.body.pass.RenderPass;
import net.distant.cosmos.core.client.render.universe.body.planet.layer.LodShards;
import net.distant.cosmos.core.client.render.universe.body.planet.layer.CachedPlanetLayer;
import net.distant.cosmos.core.client.render.universe.math.ModelMatrices;
import net.distant.cosmos.core.client.render.universe.math.ViewSpace;
import net.soul.shade.api.render.soul.SoulRenderer;
import net.soul.shade.api.sampler.SoulSampler;
import net.soul.shade.api.sampler.SoulSamplerMap;
import net.soul.shade.api.shard.Shard;
import net.soul.shade.api.state.SoulBlendMode;
import net.soul.shade.api.storage.shard.ShardBufferStorage;
import net.soul.shade.api.uniform.SoulUniformMap;
import net.soul.shade.api.uniform.SoulUniformStruct;
import org.joml.Matrix4f;
import org.joml.Vector3f;

import java.util.Arrays;
import java.util.EnumMap;
import java.util.Map;

public class SurfaceLayer extends CachedPlanetLayer<SurfaceLayer.SurfaceCache> {

    public static final float SKY_AMBIENT_STRENGTH = 0.0f;

    private static final float AMBIENT_STRENGTH = 0.04f;
    private static final float SPECULAR_STRENGTH= 1.2f;
    private static final float SHININESS = 128.0f;
    private static final float FLOW_SPEED = 1.0f;
    private static final float FLOW_INTENSITY = 0.28f;
    private static final int TIER_COUNT = DetailTier.values().length;

    private final Shard surfaceShard = new Shard();

    private final Vector3f hostLightDirection=new Vector3f();
    private final Matrix4f inverseModelMatrix = new Matrix4f();

    public SurfaceLayer() {
        surfaceShard.setName("planet")
                .setCull(true)
                .setDepthMask(true)
                .setDepthTest(true)
                .setBlend(true)
                .setBlendMode(SoulBlendMode.NONE);
    }

    static final class SurfaceCache {
        final LodShards shards = new LodShards();
        final Map<TextureChannel, SoulSampler> samplerPerTextureChannel =new EnumMap<>(TextureChannel.class);
        final SoulSamplerMap[] samplers = new SoulSamplerMap[TIER_COUNT];
        final SoulUniformMap[] uniforms = new SoulUniformMap[TIER_COUNT];
        TextureSlots slotsUsed;
        SoulUniformStruct matFull;
        SoulUniformStruct matLite;
        SoulUniformStruct bloom;
    }

    @Override
    public boolean appliesTo(Planet planet) {
        return true;
    }

    @Override
    public void render(RenderPass drawPass, Planet planet, Model placementModel, RenderData frameData, BodyLight hostLight) {
        draw(planet, placementModel, frameData, hostLight, drawPass.isSky() ? SKY_AMBIENT_STRENGTH : AMBIENT_STRENGTH, false);
    }

    @Override
    public void warm(Planet planet, RenderData frameData){
        draw(planet, planet.model, frameData, BodyLight.DEFAULT, AMBIENT_STRENGTH, true);
    }

    private void draw(Planet planet,
                      Model placementModel,
                      RenderData frameData,
                      BodyLight hostLight,
                      float ambientStrength,
                      boolean warmingUp) {
        TextureSlots textureSlots = planet.textures;
        DetailTier detailTier = frameData.tier();

        SurfaceCache surfaceCache = cache.computeIfAbsent(planet, planetKey -> new SurfaceCache());
        surfaceShard.setBuffer(ShardBufferStorage.get(surfaceCache.shards.resolve(planet.model,frameData.namespace, detailTier)));

        if (surfaceCache.slotsUsed != textureSlots) build(surfaceCache, textureSlots);

        surfaceShard.setShader(CosmosShaderManager.get(ShaderSelector.planetSurface(detailTier,textureSlots), frameData.namespace));

        Matrix4f surfaceModelMatrix = ModelMatrices.modelMatrix(placementModel.position, placementModel.rotation, placementModel.scale);
        surfaceShard.setUniformMap(constructUniforms(surfaceCache, planet, placementModel, frameData, surfaceModelMatrix, hostLight, ambientStrength, detailTier));
        surfaceShard.setSamplerMap(samplers(surfaceCache, detailTier));
        // warm pass: scale 0 so the shaders + buffers get built without anything showing up
        if (warmingUp) surfaceModelMatrix.scale(0f);
        frameData.pose(surfaceShard, surfaceModelMatrix);
        SoulRenderer.render(surfaceShard);
    }
    private void build(SurfaceCache surfaceCache, TextureSlots textureSlots) {
        surfaceCache.samplerPerTextureChannel.clear();
        for (TextureChannel channel : TextureChannel.ALL) {
            SoulSampler sampler = channel.create(textureSlots);
            if (sampler != null) surfaceCache.samplerPerTextureChannel.put(channel, sampler);
        }
        Arrays.fill(surfaceCache.samplers, null);
        Arrays.fill(surfaceCache.uniforms, null);

        // full tier gets the whole material, the lower ones only night + emissive
        surfaceCache.matFull = new SoulUniformStruct("Material")
                .set("Night", textureSlots.hasNight())
                .set("Emissive", textureSlots.hasEmissive())
                .set("Specular", textureSlots.hasSpecular())
                .set("AmbientStrength", AMBIENT_STRENGTH)
                .set("SpecularStrength", SPECULAR_STRENGTH)
                .set("Shininess", SHININESS);
        surfaceCache.matLite = new SoulUniformStruct("Material")
                .set("Night", textureSlots.hasNight())
                .set("Emissive", textureSlots.hasEmissive());

        surfaceCache.bloom = new SoulUniformStruct("Emission")
                .set("Night", textureSlots.emitNight)
                .set("Day", textureSlots.emitDay)
                .set("Strength", textureSlots.emitStrength);

        surfaceCache.slotsUsed = textureSlots;
    }
    private SoulSamplerMap samplers(SurfaceCache surfaceCache, DetailTier detailTier){
        SoulSamplerMap surfaceSamplerMap = surfaceCache.samplers[detailTier.ordinal()];
        if (surfaceSamplerMap != null) return surfaceSamplerMap;

        surfaceSamplerMap = new SoulSamplerMap();
        for(TextureChannel channel : TextureChannel.ALL){
            SoulSampler sampler = surfaceCache.samplerPerTextureChannel.get(channel);
            if (sampler != null && channel.sampledAt(detailTier)) surfaceSamplerMap.set(channel.uniform(), sampler);
        }
        surfaceCache.samplers[detailTier.ordinal()] = surfaceSamplerMap;
        return surfaceSamplerMap;
    }

    private SoulUniformMap constructUniforms(SurfaceCache surfaceCache,
                                             Planet planet,
                                             Model placementModel,
                                             RenderData frameData,
                                             Matrix4f surfaceModelMatrix,
                                             BodyLight hostLight,
                                             float ambientStrength,
                                             DetailTier detailTier){
        SoulUniformMap uniforms = surfaceCache.uniforms[detailTier.ordinal()];
        if(uniforms == null){
            uniforms= new SoulUniformMap();
            // minimal tier gets no material and no bloom at all
            if(detailTier != DetailTier.MINIMAL) {
                if (detailTier == DetailTier.FULL) {
                    if (planet.textures.hasFlow()) {
                        uniforms.setFloat("FlowSpeed", FLOW_SPEED);
                        uniforms.setFloat("FlowIntensity", FLOW_INTENSITY);
                    }
                } else {
                    uniforms.setStruct("Mat", surfaceCache.matLite);
                }
                uniforms.setStruct("Bloom", surfaceCache.bloom);
            }
            surfaceCache.uniforms[detailTier.ordinal()] = uniforms;
        }
        // the full struct is shared by every draw of this planet, so ambient has to be set again each time
        if(detailTier == DetailTier.FULL){
            surfaceCache.matFull.set("AmbientStrength", ambientStrength);
            uniforms.setStruct("Mat", surfaceCache.matFull);
        } else {
            uniforms.setFloat("AmbientStrength", ambientStrength);
        }

        Matrix4f invModel = inverseModelMatrix.set(surfaceModelMatrix).invert();

        ViewSpace.lightDirLocalView(hostLight.position(), placementModel.position, invModel, frameData.viewMat, hostLightDirection);

        uniforms.setVec3("LightDir", hostLightDirection);
        uniforms.setVec3("LightColor", hostLight.color());
        return uniforms;
    }
}