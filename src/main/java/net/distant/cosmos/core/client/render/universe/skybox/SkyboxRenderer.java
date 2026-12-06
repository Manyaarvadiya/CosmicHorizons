package net.distant.cosmos.core.client.render.universe.skybox;

import net.distant.cosmos.CosmosMod;
import net.distant.cosmos.api.universe.data.StarScape;
import net.distant.cosmos.api.universe.data.sky.Skybox;
import net.distant.cosmos.api.universe.registry.CosmosShape;
import net.distant.cosmos.api.universe.registry.shader.CosmosShader;
import net.distant.cosmos.api.universe.render.RenderData;
import net.distant.cosmos.core.client.render.universe.body.light.BodyLight;
import net.distant.cosmos.core.client.render.universe.math.ModelMatrices;
import net.minecraft.client.Minecraft;
import net.minecraft.world.phys.Vec3;
import net.soul.shade.api.context.SoulTransformBuilder;
import net.soul.shade.api.render.soul.SoulRenderer;
import net.soul.shade.api.sampler.SoulSampler;
import net.soul.shade.api.sampler.SoulSamplerMap;
import net.soul.shade.api.shard.Shard;
import net.soul.shade.api.state.SoulBlendMode;
import net.soul.shade.api.storage.shader.core.SoulShaderStorage;
import net.soul.shade.api.uniform.SoulUniformMap;
import net.soul.shade.api.utils.ShaderUtils;
import org.joml.Matrix4f;
import org.joml.Vector3f;

import java.util.IdentityHashMap;
import java.util.Map;

public class SkyboxRenderer {

    private static final Vec3 UNIT_SCALE = new Vec3(1, 1, 1);
    // under this its basicly invisible so skip the draw
    private static final float MIN_ALPHA= 0.01f;
    // shooting stars are skipped completely under this, no upload and no draw, so they never show while the sky is still bright
    private static final float SHOOTING_STAR_MIN_ALPHA = 0.3f;

    private final Shard skyboxShard = new Shard();
    private final Shard showerShard = new Shard();
    private final Map<Skybox, Matrix4f> modelMatrices=new IdentityHashMap<>();


    private final SoulUniformMap skyboxUniforms = new SoulUniformMap();
    private final SoulUniformMap showerUniforms=new SoulUniformMap();
    private final SoulSamplerMap skyboxSamplers = new SoulSamplerMap();

    private final SkyboxBaker baker = new SkyboxBaker();
    private final SkyboxTextures textures = new SkyboxTextures();
    private final SunGaze gaze= new SunGaze();
    private final ShootingStarCalculator showers = new ShootingStarCalculator();

    private SoulSampler boundSampler;

    public SkyboxRenderer(){
        skyboxShard.setDepthMask(false)
                .setDepthTest(false)
                .setCull(true)
                .setBlend(true)
                .setBlendMode(SoulBlendMode.DEFAULT);
        showerShard.setDepthMask(false)
                .setDepthTest(false)
                .setCull(true)
                .setBlend(true)
                .setBlendMode(SoulBlendMode.ADD);
    }

    public void render(RenderData renderData, StarScape starScape) {
        if (starScape == null || starScape.skybox == null) return;

        // camera forward + direction to the sun feed the sun gaze timer (looking at the sun)
        Vector3f camForward = Minecraft.getInstance().gameRenderer.getMainCamera().getLookVector().normalize();

        Vector3f sunDir = BodyLight.positionOf(starScape).sub(renderData.cameraPosition, new Vector3f());
        // camera sitting right on the light = no direction, just point down
        if(sunDir.lengthSquared() < 1e-6f) sunDir = new Vector3f(0f, -1f, 0f);
        else sunDir.normalize();

        gaze.update(camForward, sunDir);

        renderSkybox(renderData,starScape.skybox, modelMatrix(starScape), 1f);
    }

    public void renderPreview(RenderData renderData,StarScape starScape) {
        if (starScape == null || starScape.skybox == null) return;
        renderSkybox(renderData, starScape.skybox, modelMatrix(starScape), 1f);
    }

    public void render(RenderData renderData, Vec3 rot, StarScape starScape, float alpha, boolean shower) {
        if (starScape == null || starScape.skybox == null) return;
        Matrix4f modelMat = SoulTransformBuilder.getModelMatrix(Vec3.ZERO, rot, UNIT_SCALE);
        renderSkybox(renderData, starScape.skybox, modelMat, alpha);
        if (shower) renderShower(renderData, modelMat,alpha);
    }

    public void render(RenderData renderData, Matrix4f modelMat, StarScape starScape, float alpha) {
        if(starScape == null || starScape.skybox == null) return;
        renderSkybox(renderData,starScape.skybox, modelMat, alpha);
    }

    // bake outside of any bound fbo, the bake binds its own and the caller would keep drawing into the wrong one
    public void bake(StarScape starScape) {
        if (starScape == null || starScape.skybox == null || starScape.skybox.type == Skybox.Type.TEXTURE) return;
        baker.bakeIfNeeded(starScape.skybox);
    }

    public static Matrix4f orientation(StarScape starScape) {
        return SoulTransformBuilder.getModelMatrix(Vec3.ZERO, SkyboxOrientation.of(starScape.skybox),UNIT_SCALE);
    }

    public void evict(Skybox skybox) {
        modelMatrices.remove(skybox);
    }

    public void clearCache(){
        modelMatrices.clear();
        textures.clear();
        baker.clear();
        boundSampler = null;
        gaze.reset();
    }


    private void renderSkybox(RenderData renderData, Skybox skybox,Matrix4f modelMat, float alpha) {
        if(skybox.type == Skybox.Type.TEXTURE) {
            SoulSampler tex = textures.get(skybox.texturePath);
            if(tex == null || alpha < MIN_ALPHA) return;
            bind(tex);
            draw(renderData, modelMat, alpha);
            return;
        }
        baker.bakeIfNeeded(skybox);
        if (alpha < MIN_ALPHA) return;
        SoulSampler galaxy = baker.sampler();
        if(galaxy != null) bind(galaxy);
        draw(renderData, modelMat, alpha);
    }

    // skybox model is scaled to the render distance, view has no translation so it never moves with the camera
    private void draw(RenderData renderData,Matrix4f modelMat, float alpha){
        skyboxUniforms.setFloat("SunGazeTime", gaze.time())
                .setFloat("Alpha", alpha);

        CosmosShape.SKYBOX.bind(skyboxShard);
        skyboxShard.setShader(SoulShaderStorage.getShader(CosmosMod.MODID, CosmosShader.SKYBOX.path()));
        skyboxShard.setSamplerMap(skyboxSamplers);
        skyboxShard.setProjection(renderData.projMat);
        skyboxShard.setView(renderData.viewMatNoTranslation);
        skyboxShard.setModel(ModelMatrices.applyScale(modelMat, renderData.renderDistance));
        skyboxShard.setUniformMap(skyboxUniforms);
        SoulRenderer.render(skyboxShard);
    }

    private void renderShower(RenderData renderData, Matrix4f modelMat, float alpha) {
        if(alpha < SHOOTING_STAR_MIN_ALPHA) return;

        // game time is in ticks, /20 for seconds
        int count = showers.upload(showerUniforms, ShaderUtils.getGameTime() / 20.0);
        if (count <= 0) return;

        showerUniforms.setFloat("Alpha", alpha);
        CosmosShape.SKYBOX.bind(showerShard);
        showerShard.setShader(SoulShaderStorage.getShader(CosmosMod.MODID, CosmosShader.SKYBOX_METEOR_SHOWER.path()));
        showerShard.setProjection(renderData.projMat);
        showerShard.setView(renderData.viewMatNoTranslation);
        showerShard.setModel(ModelMatrices.applyScale(modelMat,renderData.renderDistance));
        showerShard.setUniformMap(showerUniforms);

        SoulRenderer.render(showerShard);
    }

    private void bind(SoulSampler sampler){
        // dont rebind the same sampler
        if(boundSampler == sampler) return;
        skyboxSamplers.set("Skybox",sampler);
        boundSampler =sampler;
    }

    private Matrix4f modelMatrix(StarScape starScape) {
        // cached per skybox object so an edited or swapped skybox never reads a stale matrix (cleared in clearCache)
        if (modelMatrices.size() > 16) modelMatrices.clear();
        return modelMatrices.computeIfAbsent(starScape.skybox,
                k -> SoulTransformBuilder.getModelMatrix(Vec3.ZERO, SkyboxOrientation.of(starScape.skybox), UNIT_SCALE));
    }
}
