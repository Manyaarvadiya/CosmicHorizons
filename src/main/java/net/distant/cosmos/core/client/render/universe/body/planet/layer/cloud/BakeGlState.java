package net.distant.cosmos.core.client.render.universe.body.planet.layer.cloud;

import com.mojang.blaze3d.systems.RenderSystem;
import org.lwjgl.opengl.GL32C;

// everything Fragment.shade() / SoulFBO leave different from how they found it: shade() turns depth test, depth mask
// and cull on, sets a blend func, disables blend with a RAW glDisable (behind the vanilla state cache), unbinds the
// texture on unit 0 and the program, and the fbo code leaves framebuffer 0 / the main viewport bound. the atmosphere
// shell (depth test off, blend on) is drawn right after the clouds and has to find the state it expects.
// restoring goes through the vanilla RenderSystem call AND the raw gl call, so the vanilla cache and the real state
// end up the same whatever the cache thought before
final class BakeGlState {

    private int framebuffer;
    private final int[] viewport = new int[4];
    private boolean depthTest, depthMask, cull, blend;
    private int blendSrcRgb, blendDstRgb, blendSrcAlpha, blendDstAlpha, blendEquationRgb, blendEquationAlpha;
    private int activeTexture, unitZeroTexture, program;

    void capture() {
        framebuffer = GL32C.glGetInteger(GL32C.GL_DRAW_FRAMEBUFFER_BINDING);
        GL32C.glGetIntegerv(GL32C.GL_VIEWPORT, viewport);
        depthTest = GL32C.glIsEnabled(GL32C.GL_DEPTH_TEST);
        depthMask = GL32C.glGetBoolean(GL32C.GL_DEPTH_WRITEMASK);
        cull = GL32C.glIsEnabled(GL32C.GL_CULL_FACE);
        blend = GL32C.glIsEnabled(GL32C.GL_BLEND);
        blendSrcRgb = GL32C.glGetInteger(GL32C.GL_BLEND_SRC_RGB);
        blendDstRgb = GL32C.glGetInteger(GL32C.GL_BLEND_DST_RGB);
        blendSrcAlpha = GL32C.glGetInteger(GL32C.GL_BLEND_SRC_ALPHA);
        blendDstAlpha = GL32C.glGetInteger(GL32C.GL_BLEND_DST_ALPHA);
        blendEquationRgb = GL32C.glGetInteger(GL32C.GL_BLEND_EQUATION_RGB);
        blendEquationAlpha = GL32C.glGetInteger(GL32C.GL_BLEND_EQUATION_ALPHA);
        program = GL32C.glGetInteger(GL32C.GL_CURRENT_PROGRAM);
        activeTexture = GL32C.glGetInteger(GL32C.GL_ACTIVE_TEXTURE);
        // the binding of unit 0 can only be read with unit 0 active, switch and switch straight back
        if (activeTexture != GL32C.GL_TEXTURE0) GL32C.glActiveTexture(GL32C.GL_TEXTURE0);
        unitZeroTexture = GL32C.glGetInteger(GL32C.GL_TEXTURE_BINDING_2D);
        if (activeTexture != GL32C.GL_TEXTURE0) GL32C.glActiveTexture(activeTexture);
    }

    void restore() {
        GL32C.glBindFramebuffer(GL32C.GL_FRAMEBUFFER, framebuffer);
        GL32C.glViewport(viewport[0], viewport[1], viewport[2], viewport[3]);

        if (depthTest) { RenderSystem.enableDepthTest(); GL32C.glEnable(GL32C.GL_DEPTH_TEST); }
        else { RenderSystem.disableDepthTest(); GL32C.glDisable(GL32C.GL_DEPTH_TEST); }
        RenderSystem.depthMask(depthMask);
        GL32C.glDepthMask(depthMask);
        if (cull) { RenderSystem.enableCull(); GL32C.glEnable(GL32C.GL_CULL_FACE); }
        else { RenderSystem.disableCull(); GL32C.glDisable(GL32C.GL_CULL_FACE); }

        if (blend) { RenderSystem.enableBlend(); GL32C.glEnable(GL32C.GL_BLEND); }
        else { RenderSystem.disableBlend(); GL32C.glDisable(GL32C.GL_BLEND); }
        RenderSystem.blendFuncSeparate(blendSrcRgb, blendDstRgb, blendSrcAlpha, blendDstAlpha);
        GL32C.glBlendFuncSeparate(blendSrcRgb, blendDstRgb, blendSrcAlpha, blendDstAlpha);
        RenderSystem.blendEquation(blendEquationRgb);
        GL32C.glBlendEquationSeparate(blendEquationRgb, blendEquationAlpha);

        RenderSystem.activeTexture(GL32C.GL_TEXTURE0);
        RenderSystem.bindTexture(unitZeroTexture);
        GL32C.glActiveTexture(GL32C.GL_TEXTURE0);
        GL32C.glBindTexture(GL32C.GL_TEXTURE_2D, unitZeroTexture);
        RenderSystem.activeTexture(activeTexture);
        GL32C.glActiveTexture(activeTexture);

        GL32C.glUseProgram(program);
    }
}
