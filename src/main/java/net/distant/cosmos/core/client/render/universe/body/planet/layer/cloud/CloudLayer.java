package net.distant.cosmos.core.client.render.universe.body.planet.layer.cloud;

import net.distant.cosmos.api.universe.data.Model;
import net.distant.cosmos.api.universe.data.object.Clouds;
import net.distant.cosmos.api.universe.data.object.Planet;
import net.distant.cosmos.api.universe.registry.shader.CosmosShader;
import net.distant.cosmos.api.universe.registry.shader.CosmosShaderManager;
import net.distant.cosmos.api.universe.registry.shader.ShaderSelector;
import net.distant.cosmos.api.universe.render.RenderData;
import net.distant.cosmos.api.universe.render.lod.DetailTier;
import net.distant.cosmos.core.client.render.universe.body.light.BodyLight;
import net.distant.cosmos.core.client.render.universe.body.pass.RenderPass;
import net.distant.cosmos.core.client.render.universe.body.planet.layer.LodShards;
import net.distant.cosmos.core.client.render.universe.body.planet.layer.CachedPlanetLayer;
import net.distant.cosmos.core.client.render.universe.body.planet.layer.surface.SurfaceLayer;
import net.distant.cosmos.core.client.render.universe.gl.PolygonOffset;
import net.distant.cosmos.core.client.render.universe.math.ModelMatrices;
import net.distant.cosmos.core.client.render.universe.math.ViewSpace;
import net.soul.shade.api.sampler.SoulSampler;
import net.soul.shade.api.sampler.SoulSamplerMap;
import net.soul.shade.api.sampler.SoulSamplerParameter;
import net.soul.shade.api.shard.Shard;
import net.soul.shade.api.state.SoulBlendMode;
import net.soul.shade.api.storage.shard.ShardBufferStorage;
import net.soul.shade.api.uniform.SoulUniformMap;
import org.joml.Matrix4f;
import org.joml.Vector3f;

public class CloudLayer extends CachedPlanetLayer<CloudLayer.CloudCache> {

    private static final float CLOUD_SCALE_RATIO = 1.015f;
    private static final float AMBIENT_STRENGTH = 0.05f;

    // baked by tools/bake_cloud_lattice.py, one shared map for every planet and tier
    private static final String CLOUD_LATTICE_TEXTURE = "cosmos:textures/universe/misc/cloud_lattice.png";

    private final Shard shard = new Shard();
    // bakes the field of the planets that are close enough, ONCE, the shell then reads it back with one fetch
    private final CloudBakery bakery = new CloudBakery();
    private SoulSamplerMap cloudLatticeSamplers;
    private final Vector3f lightDirectionLocalView = new Vector3f();
    private final Matrix4f inverseModelScratch = new Matrix4f();

    public CloudLayer() {
        shard.setName("cloud")
                .setCull(true)
                .setDepthMask(false)
                .setDepthTest(true)
                .setBlend(true)
                .setBlendMode(SoulBlendMode.DEFAULT);
    }

    static final class CloudCache {
        final LodShards shards = new LodShards();
        SoulUniformMap animated;
        SoulUniformMap still;
        // the baked shader has its own uniform set (no Size / Wind, those went into the bake)
        SoulUniformMap baked;
    }

    // where the baked field of this planet is: the sampler of its bake fbo and the face width of the atlas in it
    private record BakedSource(SoulSamplerMap samplers, float face) {}

    // only used to compile the baked program in warm(), the values do not matter
    private final BakedSource warmSource = new BakedSource(null, 512f);

    @Override
    public boolean appliesTo(Planet planet){
        return planet.clouds != null;
    }

    // has to run outside of any bound fbo, MainRenderer calls it before it starts drawing bodies
    public void beginBakes() {
        bakery.beginFrame();
    }

    public void bake(Planet planet, DetailTier tier) {
        if (planet.clouds != null) bakery.bake(planet, tier);
    }

    @Override
    public void render(RenderPass drawPass, Planet planet, Model placementModel, RenderData frameData, BodyLight hostLight) {
        BakedSource bakedSource = null;
        if (frameData.tier().isAtLeastAsFineAs(DetailTier.MEDIUM)) {
            CloudBakery.Slot slot = bakery.current(planet);
            if (slot != null) bakedSource = new BakedSource(slot.samplers(), slot.face());
        }
        draw(planet, placementModel, frameData, hostLight, drawPass.isSky() ? SurfaceLayer.SKY_AMBIENT_STRENGTH : AMBIENT_STRENGTH, false, bakedSource);
    }

    @Override
    public void warm(Planet planet, RenderData frameData){
        draw(planet, planet.model, frameData, BodyLight.DEFAULT, AMBIENT_STRENGTH, true, null);
        // the baked program gets compiled here too (any texture will do for the sampler), otherwise it hitches on the first bake
        if (frameData.tier().isAtLeastAsFineAs(DetailTier.MEDIUM)) {
            draw(planet, planet.model, frameData, BodyLight.DEFAULT, AMBIENT_STRENGTH, true,
                    new BakedSource(latticeSamplers(), warmSource.face()));
        }
    }

    @Override
    public void evict(Planet planet) {
        super.evict(planet);
        bakery.evict(planet);
    }

    @Override
    public void clear() {
        super.clear();
        bakery.clear();
    }

    // a planet that has no atlas (yet): the first frames of a bake, no free slot, or the bake switched off.
    // the animated 6 octave shader is only the reference for the switch now, everything else gets the cheap still one
    private static CosmosShader shaderWithoutAtlas(DetailTier tier) {
        if (!CloudBakery.isOff() && tier.isAtLeastAsFineAs(DetailTier.HIGH)) return CosmosShader.PLANET_CLOUD_LOD3;
        return ShaderSelector.cloud(tier);
    }

    private void draw(Planet planet,
                      Model placementModel,
                      RenderData frameData,
                      BodyLight hostLight,
                      float ambientStrength,
                      boolean warmingUp,
                      BakedSource bakedSource) {
        DetailTier tier = frameData.tier();
        CloudCache cloudCache=cache.computeIfAbsent(planet, planetKey -> new CloudCache());

        CosmosShader cloudShader = bakedSource != null ? CosmosShader.PLANET_CLOUD_BAKED : shaderWithoutAtlas(tier);
        shard.setBuffer(ShardBufferStorage.get(cloudCache.shards.resolve(planet.model, frameData.namespace,tier)));
        shard.setShader(CosmosShaderManager.get(cloudShader, frameData.namespace));
        shard.setSamplerMap(bakedSource != null ? bakedSource.samplers() : latticeSamplers());

        float shellScale = placementModel.scale * CLOUD_SCALE_RATIO;
        Matrix4f modelMat = ModelMatrices.modelMatrix(placementModel.position, placementModel.rotation, shellScale);

        // speed and morph only get sent to the shaders that animate (the baked one and the direct 6 octave one)
        boolean isAnimated = cloudShader == CosmosShader.PLANET_CLOUD;
        shard.setUniformMap(constructUniforms(cloudCache, planet, placementModel, frameData, modelMat, hostLight, ambientStrength, isAnimated, bakedSource));
        if(warmingUp) modelMat.scale(0f);
        frameData.pose(shard, modelMat);
        // offset so the shell doesnt z fight the surface
        PolygonOffset.render(shard, -1.0F, -1.0F);
    }

    private SoulSamplerMap latticeSamplers() {
        if (cloudLatticeSamplers == null) {
            // linear + repeat, no mips: the shader does the 3d lookup with plain bilinear and the texture tiles
            cloudLatticeSamplers = new SoulSamplerMap().set("CloudLattice",
                    new SoulSampler(CLOUD_LATTICE_TEXTURE)
                            .setFilter(SoulSamplerParameter.Linear)
                            .setWrapS(SoulSamplerParameter.Repeat)
                            .setWrapT(SoulSamplerParameter.Repeat));
        }
        return cloudLatticeSamplers;
    }

    private SoulUniformMap constructUniforms(CloudCache cloudCache,
                                             Planet planet,
                                             Model placementModel,
                                             RenderData frameData,
                                             Matrix4f modelMat,
                                             BodyLight hostLight,
                                             float ambientStrength,
                                             boolean isAnimated,
                                             BakedSource bakedSource){
        Clouds clouds = planet.clouds;
        SoulUniformMap uniforms = bakedSource != null ? cloudCache.baked : isAnimated ? cloudCache.animated : cloudCache.still;
        if (uniforms == null) {
            uniforms = new SoulUniformMap();
            if(bakedSource != null) cloudCache.baked = uniforms;
            else if(isAnimated) cloudCache.animated = uniforms;
            else cloudCache.still= uniforms;
        }

        Matrix4f inverseModel = inverseModelScratch.set(modelMat).invert();

        ViewSpace.lightDirLocalView(hostLight.position(), placementModel.position, inverseModel, frameData.viewMat, lightDirectionLocalView);
        uniforms.setVec3("LightDir",lightDirectionLocalView);
        uniforms.setVec3("LightColor", hostLight.color());
        uniforms.setVec4("CloudColor", clouds.color);
        uniforms.setFloat("AmbientStrength", ambientStrength);

        if (bakedSource != null) {
            // spin and morph are turned in the shader from the game clock, the atlas itself never changes
            uniforms.setFloat("Speed", clouds.speed);
            uniforms.setFloat("Morph", clouds.morph);
            uniforms.setFloat("Density", clouds.density);
            uniforms.setFloat("AtlasFace", bakedSource.face());
            return uniforms;
        }

        if (isAnimated){
            uniforms.setFloat("Speed", clouds.speed);
            uniforms.setFloat("Morph", clouds.morph);
        }
        uniforms.setFloat("Wind", clouds.wind);
        uniforms.setFloat("Density", clouds.density);
        uniforms.setFloat("Size", clouds.size);

        return uniforms;
    }
}