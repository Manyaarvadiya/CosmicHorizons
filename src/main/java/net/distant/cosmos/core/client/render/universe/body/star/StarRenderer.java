package net.distant.cosmos.core.client.render.universe.body.star;

import net.distant.cosmos.api.universe.data.Model;
import net.distant.cosmos.api.universe.data.object.Star;
import net.distant.cosmos.api.universe.registry.CosmosShape;
import net.distant.cosmos.api.universe.registry.CosmosTexture;
import net.distant.cosmos.api.universe.registry.shader.CosmosShaderManager;
import net.distant.cosmos.api.universe.registry.shader.ShaderSelector;
import net.distant.cosmos.api.universe.render.RenderData;
import net.distant.cosmos.core.client.render.universe.body.BodyRenderer;
import net.distant.cosmos.core.client.render.universe.body.light.BodyLight;
import net.distant.cosmos.core.client.render.universe.debug.BoundRenderer;
import net.distant.cosmos.core.client.render.universe.math.ModelMatrices;
import net.soul.shade.api.render.soul.SoulRenderer;
import net.soul.shade.api.sampler.SoulSamplerMap;
import net.soul.shade.api.shard.Color;
import net.soul.shade.api.shard.Shard;
import net.soul.shade.api.state.SoulBlendMode;
import net.soul.shade.api.uniform.SoulUniformMap;
import org.joml.Matrix4f;
public class StarRenderer implements BodyRenderer<Star> {


    private static final float THICKNESS = 0.07f;

    private final Shard shard = new Shard();

    private final SoulUniformMap temperatureUniforms = new SoulUniformMap();
    private final SoulUniformMap presetUniforms = new SoulUniformMap();

    private SoulSamplerMap samplers;

    public StarRenderer(){
        shard.setName("star")
                .setDepthTest(true)
                .setDepthMask(false)
                .setCull(true)
                .setBlend(true)
                .setBlendMode(SoulBlendMode.ADD);
    }

    @Override
    public Class<Star> bodyType() {
        return Star.class;
    }

    @Override
    public void render(Star star, RenderData starFrameData,BodyLight starLight, Color debugColor){
        draw(star, star.model, starFrameData, debugColor, false);
    }

    @Override
    public void renderSky(Star star, Model placement, RenderData starFrameData, BodyLight starLight) {
        draw(star, placement, starFrameData, null, false);
    }

    @Override
    public void warm(Star star, RenderData starFrameData) {
        draw(star, star.model, starFrameData,null, true);
    }
    private SoulSamplerMap samplers(){
        if(samplers == null) samplers = new SoulSamplerMap().set("Gradient", CosmosTexture.TEMPERATURE.sampler());
        return samplers;
    }

    private void draw(Star star,
                      Model placement,
                      RenderData starFrameData,
                      Color debugColor,
                      boolean hidden){
        boolean useTemperature=star.colorMode == Star.ColorMode.TEMP;
        SoulUniformMap uniforms = useTemperature ? temperatureUniforms : presetUniforms;

        shard.setShader(CosmosShaderManager.get(ShaderSelector.star(star.colorMode, starFrameData.tier()), starFrameData.namespace));
        if(useTemperature){
            uniforms.setFloat("Temperature", star.temperatureK);
        }else {
            // rim used to be called sun, Defaults still says STAR_SUN_COLOR
            uniforms.setVec3("Rim", star.rim);
            uniforms.setVec3("Core", star.core);
            uniforms.setVec3("Bloom", star.bloom);
        }
        // thickness needs to be removed later
        uniforms.setFloat("Thickness", THICKNESS);
        uniforms.setFloat("Intensity", star.luminosity);
        CosmosShape.INVERTED_CUBE.bind(shard);
        shard.setSamplerMap(samplers());
        shard.setUniformMap(uniforms);
        Matrix4f modelMat = ModelMatrices.modelMatrix(placement.position, placement.rotation, placement.scale);

        if(hidden) modelMat.scale(0f);
        starFrameData.pose(shard, modelMat);

        SoulRenderer.render(shard);
        if(!hidden) BoundRenderer.drawDebugBox(debugColor, modelMat, starFrameData);
    }
}