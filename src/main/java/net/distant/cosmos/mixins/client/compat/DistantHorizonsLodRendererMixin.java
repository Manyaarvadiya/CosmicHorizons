package net.distant.cosmos.mixins.client.compat;

import net.distant.cosmos.core.client.render.universe.compat.DistantHorizonsCompat;
import net.distant.cosmos.core.client.render.universe.compat.ShaderCompat;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(targets = "com.seibel.distanthorizons.core.render.renderer.LodRenderer", remap = false)
public abstract class DistantHorizonsLodRendererMixin {

    @Inject(method = "render", at = @At("HEAD"), cancellable = true, remap = false, require = 0)
    private void cosmos$beforeLodRender(@Coerce Object renderParam, @Coerce Object profiler, CallbackInfo ci) {
        // lods are off in space, in shadow passes and once they faded out by altitude
        if (DistantHorizonsCompat.shouldSkipLodRendering()) {
            ci.cancel();
        }
    }

    @Inject(method = "render", at = @At("RETURN"), remap = false, require = 0)
    private void cosmos$afterLodRender(@Coerce Object renderParam, @Coerce Object profiler, CallbackInfo ci) {
        // the matrices and depth of the pass that just ran, the sky shaders need them
        DistantHorizonsCompat.captureLodRender(renderParam);
    }

    @Inject(method = "renderDeferred", at = @At("HEAD"), cancellable = true, remap = false, require = 0)
    private void cosmos$beforeDeferredLodRender(@Coerce Object renderParam, @Coerce Object profiler, CallbackInfo ci) {
        // iris keeps the lod depth of the last frame dh drew, that old depth would punch holes in the sky
        if(DistantHorizonsCompat.shouldSkipLodRendering()){
            ShaderCompat.clearIrisDhDepth();
            ci.cancel();
        }
    }

    @Inject(method = "renderDeferred", at = @At("RETURN"), remap = false, require = 0)
    private void cosmos$afterDeferredLodRender(@Coerce Object renderParam, @Coerce Object profiler, CallbackInfo ci){
        DistantHorizonsCompat.captureLodRender(renderParam);
    }
}
