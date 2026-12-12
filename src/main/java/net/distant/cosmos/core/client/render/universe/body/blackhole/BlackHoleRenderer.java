package net.distant.cosmos.core.client.render.universe.body.blackhole;

import net.distant.cosmos.api.universe.data.Model;
import net.distant.cosmos.api.universe.data.object.BlackHole;
import net.distant.cosmos.api.universe.registry.CosmosFramebuffer;
import net.distant.cosmos.api.universe.registry.CosmosShape;
import net.distant.cosmos.api.universe.registry.CosmosTexture;
import net.distant.cosmos.api.universe.registry.shader.CosmosShader;
import net.distant.cosmos.api.universe.registry.shader.CosmosShaderManager;
import net.distant.cosmos.api.universe.registry.shader.ShaderSelector;
import net.distant.cosmos.api.universe.render.RenderData;
import net.distant.cosmos.core.client.render.universe.body.BodyRenderer;
import net.distant.cosmos.core.client.render.universe.body.light.BodyLight;
import net.distant.cosmos.core.client.render.universe.compat.ShaderCompat;
import net.distant.cosmos.core.client.render.universe.debug.BoundRenderer;
import net.distant.cosmos.core.client.render.universe.math.ModelMatrices;
import net.minecraft.client.Minecraft;
import net.soul.shade.api.frame.buffer.SoulFBO;
import net.soul.shade.api.render.soul.SoulRenderer;
import net.soul.shade.api.sampler.SoulSampler;
import net.soul.shade.api.sampler.SoulSamplerMap;
import net.soul.shade.api.shard.Color;
import net.soul.shade.api.shard.Shard;
import net.soul.shade.api.state.SoulBlendMode;
import net.soul.shade.api.uniform.SoulUniformMap;
import net.soul.shade.api.uniform.SoulUniformStruct;
import org.joml.Matrix4f;
import org.joml.Vector3f;

// todo : add a pulsar/neutron star/magnetar as they have been demanded by pacific
public class BlackHoleRenderer implements BodyRenderer<BlackHole> {

    private final Shard shard = new Shard();

    public BlackHoleRenderer() {
        shard.setName("blackhole")
                .setDepthTest(false)
                .setDepthMask(true)
                .setCull(true)
                .setBlend(true)
                .setBlendMode(SoulBlendMode.DEFAULT);
    }
    @Override
    public Class<BlackHole> bodyType() {
        return BlackHole.class;
    }

    @Override
    public void render(BlackHole blackHole,RenderData renderData, BodyLight light, Color debugColor) {
        draw(blackHole, blackHole.model, renderData, debugColor, false);
    }

    @Override
    public void renderSky(BlackHole blackHole, Model placement, RenderData renderData, BodyLight light) {
        draw(blackHole, placement, renderData, null, false);
    }

    // no wander it was lagging in gaia when i joined
    @Override
    public void warm(BlackHole blackHole, RenderData renderData) {
        draw(blackHole, blackHole.model, renderData, null, true);
    }

    // editor preview: the background is a texture the caller baked, so the game frame and DEFERRED stay out of it
    public void renderPreview(BlackHole blackHole, RenderData renderData, int backgroundTex) {
        Matrix4f modelMat = ModelMatrices.modelMatrix(blackHole.model.position, blackHole.model.rotation, blackHole.model.scale);
        SoulSamplerMap samplerMap = new SoulSamplerMap();
        if(blackHole.colorMode != BlackHole.ColorMode.WARP) {
            samplerMap.set("Gradient", CosmosTexture.TEMPERATURE.sampler());
        }

        CosmosShape.INVERTED_CUBE.bind(shard);
        renderData.pose(shard, modelMat);
        drawDisc(blackHole, backgroundTex, samplerMap, renderData);
    }

    public void depth(boolean enabled) {
        shard.setDepthTest(enabled);
    }

    private void draw(BlackHole blackHole,
                      Model placement,
                      RenderData renderData,
                      Color debugColor,
                      boolean hidden) {
        Matrix4f modelMat = ModelMatrices.modelMatrix(placement.position, placement.rotation, placement.scale);
        int bgTex = ShaderCompat.isDrawingSkyOverlay()
                ? ShaderCompat.activeOverlayColorTextureId()
                : Minecraft.getInstance().getMainRenderTarget().getColorTextureId();
        SoulSamplerMap samplerMap = new SoulSamplerMap()
                .set("Diffuse", new SoulSampler(bgTex));

        if(blackHole.colorMode != BlackHole.ColorMode.WARP) {
            samplerMap.set("Gradient", CosmosTexture.TEMPERATURE.sampler());
        }

        CosmosShape.INVERTED_CUBE.bind(shard);
        // warm pass draws at zero scale now, now wonder there were flashes
        if (hidden) modelMat.scale(0f);
        renderData.pose(shard, modelMat);

        SoulFBO fbo = CosmosFramebuffer.DEFERRED.get();
        compose(fbo, samplerMap, renderData);
        drawDisc(blackHole, fbo.getColorTexture(), samplerMap, renderData);

        if(!hidden) BoundRenderer.drawDebugBox(debugColor, modelMat, renderData);
    }

    // for non editor / gui renders
    private void compose(SoulFBO fbo, SoulSamplerMap samplerMap, RenderData renderData) {
        fbo.bind();
        shard.setSamplerMap(samplerMap);
        shard.setUniformMap(new SoulUniformMap().setVec2("ScreenSize", renderData.screenDimensions));
        shard.setShader(CosmosShaderManager.get(CosmosShader.BLACK_HOLE_COMPOSITE, renderData.namespace));
        SoulRenderer.render(shard);
        fbo.unbind();
    }

    private void drawDisc(BlackHole blackHole, int backgroundTex, SoulSamplerMap samplerMap, RenderData renderData) {
        SoulSamplerMap finalSampler = samplerMap.copy().set("Diffuse", new SoulSampler(backgroundTex));

        SoulUniformMap uniforms = new SoulUniformMap();
        uniforms.setVec3("CameraPosition", renderData.cameraPosition);
        uniforms.setFloat("Fov", renderData.fov);
        // aspect ratio is now passed individually
        uniforms.setFloat("AspectRatio", renderData.aspectRatio);

        if (blackHole.colorMode == BlackHole.ColorMode.TEMP){
            uniforms.setFloat("Temperature", blackHole.temperatureK);
        }
        if (blackHole.colorMode != BlackHole.ColorMode.WARP){
            // put all the disc stuff in a struct
            uniforms.setStruct("Disc", buildDisc(blackHole));
        }
        CosmosShader shaderKey = ShaderSelector.blackHole(blackHole.colorMode);

        shard.setUniformMap(uniforms);
        shard.setSamplerMap(finalSampler);
        shard.setShader(CosmosShaderManager.get(shaderKey, renderData.namespace));
        SoulRenderer.render(shard);
    }

    private SoulUniformStruct buildDisc(BlackHole blackHole) {
        SoulUniformStruct disc = new SoulUniformStruct("Accretion");

        if(blackHole.colorMode == BlackHole.ColorMode.PRE){
            disc.set("Inner", blackHole.accretionInnerColor)
                    .set("Middle", blackHole.accretionMiddleColor)
                    .set("Outer", blackHole.accretionOuterColor)
                    .set("Bloom", blackHole.bloomColor);
        }


        disc.set("Params", new Vector3f(blackHole.accretionScale, blackHole.accretionSpeed, blackHole.accretionTwist))
                .set("BloomStrength", blackHole.bloomStrength);

        //SoulUniformStruct params
        return disc;
    }
}