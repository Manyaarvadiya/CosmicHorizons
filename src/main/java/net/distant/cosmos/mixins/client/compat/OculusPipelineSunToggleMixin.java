package net.distant.cosmos.mixins.client.compat;

import net.distant.cosmos.core.client.render.universe.compat.ShaderCompat;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Pseudo
@Mixin(targets = "net.irisshaders.iris.pipeline.IrisRenderingPipeline", remap = false)
public abstract class OculusPipelineSunToggleMixin {

    @Inject(method = "shouldRenderSun()Z", at = @At("HEAD"), cancellable = true, remap = false, require = 0)
    private void cosmos$hideShaderVanillaSun(CallbackInfoReturnable<Boolean> cir) {
        // the pack draws its own sun / moon sprite, off while ours is drawn instead
        if(ShaderCompat.shouldReplaceShaderSun()) {
            cir.setReturnValue(false);
        }
    }

    @Inject(method = "shouldRenderMoon()Z", at = @At("HEAD"), cancellable = true, remap = false, require = 0)
    private void cosmos$hideShaderVanillaMoon(CallbackInfoReturnable<Boolean> cir) {
        if (ShaderCompat.shouldReplaceShaderMoon()) {
            cir.setReturnValue(false);
        }
    }
}
