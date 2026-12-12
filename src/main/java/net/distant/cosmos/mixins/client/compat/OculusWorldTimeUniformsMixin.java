package net.distant.cosmos.mixins.client.compat;

import net.distant.cosmos.core.client.render.universe.compat.ShaderCompat;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Pseudo
@Mixin(targets = "net.irisshaders.iris.uniforms.WorldTimeUniforms", remap = false)
public abstract class OculusWorldTimeUniformsMixin {

    @Inject(method = "getWorldDayTime()J", at = @At("HEAD"), cancellable=true, remap = false, require = 0)
    private static void cosmos$timeFromStarAngle(CallbackInfoReturnable<Long> cir) {
        // packs decide day or night from this, it has to follow the cosmos star too
        if (!ShaderCompat.isCosmosSunActive()) return;
        // angle is a fraction of a day, 0 at sunrise, so times 24000 gives the same tick scale vanilla uses
        cir.setReturnValue((long) (ShaderCompat.getCosmosSunAngle() * 24000f));
    }
}
