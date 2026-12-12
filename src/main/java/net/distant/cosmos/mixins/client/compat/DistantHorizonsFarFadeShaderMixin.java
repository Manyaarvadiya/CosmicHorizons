package net.distant.cosmos.mixins.client.compat;

import net.distant.cosmos.core.client.render.universe.compat.DistantHorizonsCompat;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(targets = {
        "com.seibel.distanthorizons.common.render.openGl.postProcessing.fade.GlDhFarFadeShader",
        "com.seibel.distanthorizons.common.render.openGl.postProcessing.fade.GlDhFarFadeShader_forge"
}, remap = false)
public abstract class DistantHorizonsFarFadeShaderMixin {

    @Inject(method = "onApplyUniforms", at = @At("TAIL"), remap = false, require = 0)
    private void cosmos$afterApplyFarFadeUniforms(@Coerce Object renderParam, CallbackInfo ci) {
        // at the tail dh already set its own uniforms, ours only overwrites the two fade distances
        DistantHorizonsCompat.applyFarFadeUniformOverride();
    }
}
