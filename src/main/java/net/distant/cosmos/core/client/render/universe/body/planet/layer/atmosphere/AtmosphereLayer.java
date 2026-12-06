package net.distant.cosmos.core.client.render.universe.body.planet.layer.atmosphere;

import net.distant.cosmos.api.universe.data.Model;
import net.distant.cosmos.api.universe.data.object.Atmosphere;
import net.distant.cosmos.api.universe.data.object.Planet;
import net.distant.cosmos.api.universe.registry.CosmosShape;
import net.distant.cosmos.api.universe.registry.shader.CosmosShaderManager;
import net.distant.cosmos.api.universe.registry.shader.ShaderSelector;
import net.distant.cosmos.api.universe.render.RenderData;
import net.distant.cosmos.api.universe.render.cull.CullBounds;
import net.distant.cosmos.core.client.render.universe.body.light.BodyLight;
import net.distant.cosmos.core.client.render.universe.body.pass.RenderPass;
import net.distant.cosmos.core.client.render.universe.body.planet.layer.CachedPlanetLayer;
import net.distant.cosmos.core.client.render.universe.math.ModelMatrices;
import net.distant.cosmos.core.client.render.universe.math.ViewSpace;
import net.soul.shade.api.render.soul.SoulRenderer;
import net.soul.shade.api.shard.Shard;
import net.soul.shade.api.state.SoulBlendMode;
import net.soul.shade.api.uniform.SoulUniformMap;
import org.joml.Matrix4f;
import org.joml.Vector3f;

public class AtmosphereLayer extends CachedPlanetLayer<SoulUniformMap> {

    public static final float ATM_SCALE_RATIO = CullBounds.ATMOSPHERE_RATIO;

    private final Shard shard = new Shard();
    private final Vector3f ldir = new Vector3f();


    public AtmosphereLayer() {
        shard.setName("atmosphere")
                .setCull(true)
                .setDepthMask(false)
                .setDepthTest(false)
                .setBlend(true)
                .setBlendMode(SoulBlendMode.DEFAULT);
    }

    public static float boundingScale(Planet planet) {
        return CullBounds.boundingScale(planet);
    }

    @Override
    public boolean appliesTo(Planet planet){
        return planet.hasAtmosphere();
    }

    @Override
    public void render(RenderPass pass, Planet planet, Model placement, RenderData renderData, BodyLight light){
        draw(planet, placement, renderData, light, false);
    }

    @Override
    public void warm(Planet planet, RenderData renderData){
        draw(planet, planet.model, renderData, BodyLight.DEFAULT, true);
    }

    private void draw(Planet planet,
                      Model placement,
                      RenderData renderData,
                      BodyLight light,
                      boolean hidden) {
        float rad = placement.scale;
        float shell = rad*ATM_SCALE_RATIO;

        CosmosShape.INVERTED_CUBE.bind(shard);
        shard.setShader(CosmosShaderManager.get(ShaderSelector.atmosphere(renderData.tier()), renderData.namespace));
        shard.setUniformMap(constructUniforms(planet, placement, renderData, light, rad, shell));

        Matrix4f shellMatrix = ModelMatrices.modelMatrix(placement.position, placement.rotation, shell);

        if(hidden) shellMatrix.scale(0f);
        renderData.pose(shard, shellMatrix);


        SoulRenderer.render(shard);
    }

    private SoulUniformMap constructUniforms(Planet planet,
                                             Model placement,
                                             RenderData renderData,
                                             BodyLight light,
                                             float rad,
                                             float shell) {
        Atmosphere atmosphere = planet.atmosphere;
        SoulUniformMap uniforms = cache.computeIfAbsent(planet, cachedPlanet -> new SoulUniformMap());

        ViewSpace.lightDirView(light.position(), placement.position, renderData.viewMat, ldir);

        uniforms.setVec3("LightDir", ldir);
        uniforms.setFloat("Radius", rad);
        // shell minus planet, not Atmosphere.thickness (nothing reads that one)
        uniforms.setFloat("Thickness", shell - rad);
        uniforms.setVec3("WaveLength", atmosphere.wavelength);
        // note: more = lower
        uniforms.setFloat("Falloff", atmosphere.falloff);
        uniforms.setFloat("Scatter", atmosphere.scatter);

        return uniforms;
    }
}