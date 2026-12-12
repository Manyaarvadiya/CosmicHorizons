package net.distant.cosmos.mixins.client.compat;

import net.distant.cosmos.core.client.render.universe.compat.DistantHorizonsCompat;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(targets = "com.seibel.distanthorizons.core.api.internal.ClientApi", remap = false)
public abstract class DistantHorizonsClientApiMixin {

    @Inject(method = "renderLods", at = @At("HEAD"), cancellable = true, remap = false, require = 0)
    private void cosmos$beforeRenderLods(CallbackInfo ci) {
        // no lods in the shadow map or in soulshade's own level pass
        if (DistantHorizonsCompat.isShadowOrSoulShadePass()){
            ci.cancel();
            return;
        }
        DistantHorizonsCompat.beginDhMainTargetPass(true);
    }

    @Inject(method = "renderLods", at = @At("RETURN"), remap = false, require = 0)
    private void cosmos$afterRenderLods(CallbackInfo ci) {
        DistantHorizonsCompat.endDhMainTargetPass(true);
    }

    @Inject(method = "renderDeferredLodsForShaders", at = @At("HEAD"), cancellable = true, remap = false, require = 0)
    private void cosmos$beforeRenderDeferredLods(CallbackInfo ci) {
        // deferred is what dh draws for shaderpacks, same rule as above
        if (DistantHorizonsCompat.isShadowOrSoulShadePass()) {
            ci.cancel();
            return;
        }
        DistantHorizonsCompat.beginDhMainTargetPass();
    }

    @Inject(method = "renderDeferredLodsForShaders", at = @At("RETURN"), remap = false, require = 0)
    private void cosmos$afterRenderDeferredLods(CallbackInfo ci) {
        DistantHorizonsCompat.endDhMainTargetPass(false);
    }

    @Inject(method = "renderFadeOpaque", at = @At("HEAD"), cancellable = true, remap = false, require = 0)
    private void cosmos$beforeRenderFadeOpaque(CallbackInfo ci){
        // dh's own far fade passes, skipped while we fade the lods by altitude (see shouldSkipFadePass)
        if(DistantHorizonsCompat.shouldSkipFadePass()) {
            ci.cancel();
            return;
        }
        DistantHorizonsCompat.beginDhMainTargetPass();
    }

    @Inject(method = "renderFadeOpaque", at = @At("RETURN"), remap = false, require = 0)
    private void cosmos$afterRenderFadeOpaque(CallbackInfo ci){
        DistantHorizonsCompat.endDhMainTargetPass(false);
    }

    @Inject(method = "renderFadeTransparent", at = @At("HEAD"), cancellable = true, remap = false, require = 0)
    private void cosmos$beforeRenderFadeTransparent(CallbackInfo ci) {
        if(DistantHorizonsCompat.shouldSkipFadePass()) {
            ci.cancel();
            return;
        }
        DistantHorizonsCompat.beginDhMainTargetPass();
    }

    @Inject(method = "renderFadeTransparent", at = @At("RETURN"), remap = false, require = 0)
    private void cosmos$afterRenderFadeTransparent(CallbackInfo ci) {
        DistantHorizonsCompat.endDhMainTargetPass(false);
    }
}
