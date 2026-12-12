package net.distant.cosmos.core.client.render.universe.skybox;

import net.distant.cosmos.CosmosMod;
import net.distant.cosmos.api.universe.data.sky.Skybox;
import net.distant.cosmos.api.universe.registry.post.CosmosPostEffect;
import net.distant.cosmos.api.universe.registry.shader.ShaderSelector;
import net.soul.shade.api.frame.buffer.SoulFBO;
import net.soul.shade.api.sampler.SoulSampler;
import net.soul.shade.api.shader.effect.SoulPostEffect;
import net.soul.shade.api.shader.effect.SoulPostEffectFragment;
import net.soul.shade.api.storage.shader.post.SoulPostShaderStorage;
import net.soul.shade.api.storage.shader.post.effect.SoulPostEffectStorage;
import net.soul.shade.api.uniform.SoulUniformMap;
import org.joml.Vector3f;

final class SkyboxBaker {

    private static final String BAKE_FRAGMENT = "bake_galaxy";

    private static final Vector3f DEFAULT_QUASAR_COLOR = new Vector3f(0.557f, 0.5f, 0.6f);

    private SoulPostEffect effect;
    private SoulSampler sampler;
    private int texture = -1;
    private Skybox baked;

    // bakes the galaxy into an fbo, only once per skybox (baked == skybox check).
    // PRE type uses the colors from the json, anything else keeps the shader defaults
    void bakeIfNeeded(Skybox skybox) {
        if(baked == skybox) return;

        SoulPostEffect galaxy = effect();
        if (galaxy == null) return;

        SoulPostEffectFragment bakeFrag = galaxy.getFragment(BAKE_FRAGMENT);
        if (bakeFrag == null) {
            effect = null;
            return;
        }
        bakeFrag.setShader(SoulPostShaderStorage.get(CosmosMod.MODID, ShaderSelector.skyboxBake(skybox.shape).path()));

        SoulUniformMap bakeUniforms = new SoulUniformMap();
        bakeUniforms.setFloat("Seed", (float) skybox.seed);
        if(skybox.type == Skybox.Type.PRE) {
            bakeUniforms.setBool("Custom", true);
            if (skybox.coreColor != null)   bakeUniforms.setVec3("CoreColor", skybox.coreColor);
            if (skybox.middleColor != null) bakeUniforms.setVec3("MiddleColor", skybox.middleColor);
            if(skybox.edgeColor != null)   bakeUniforms.setVec3("EdgeColor", skybox.edgeColor);
            if(skybox.isQuasar()) {
                Vector3f qColor = skybox.quasarColor != null ? skybox.quasarColor : new Vector3f(DEFAULT_QUASAR_COLOR);
                bakeUniforms.setVec3("QuasarColor", qColor);
            } else {
                bakeUniforms.setFloat("Distance", skybox.distance);
            }
        } else {
            bakeUniforms.setBool("Custom", false);
            if (skybox.isQuasar()){
                bakeUniforms.setVec3("QuasarColor", new Vector3f(DEFAULT_QUASAR_COLOR));
            } else {
                bakeUniforms.setFloat("Distance", skybox.distance);
            }
        }


        bakeFrag.setUniformMap(bakeUniforms);
        galaxy.shade();
        baked= skybox;
    }

    SoulSampler sampler() {
        SoulPostEffect galaxy = effect();
        if (galaxy == null) return null;
        SoulPostEffectFragment bakeFrag = galaxy.getFragment(BAKE_FRAGMENT);
        if (bakeFrag == null) {
            effect = null;
            baked = null;
            return null;
        }
        SoulFBO fbo = bakeFrag.getFBO();
        // fbo can be missing before the first shade, so shade once and look again
        if(fbo == null) {
            galaxy.shade();
            bakeFrag = galaxy.getFragment(BAKE_FRAGMENT);
            if (bakeFrag == null) return null;
            fbo = bakeFrag.getFBO();
        }
        if (fbo == null) return null;
        int colorTexture = fbo.getColorTexture();
        if(sampler == null || texture != colorTexture) {
            sampler= new SoulSampler(colorTexture);
            texture=colorTexture;
        }
        return sampler;
    }

    void clear(){
        effect = null;
        sampler = null;
        texture = -1;
        baked = null;
    }

    private SoulPostEffect effect(){
        if (effect == null) effect = SoulPostEffectStorage.getEffect(CosmosMod.MODID, CosmosPostEffect.SKYBOX.path());
        return effect;
    }
}
