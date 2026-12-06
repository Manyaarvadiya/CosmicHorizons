package net.distant.cosmos.mixins.client.suit.particle;

import net.distant.cosmos.core.client.input.suit.SpaceSuitInputState;
import net.minecraft.client.particle.Particle;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Particle.class)
public abstract class ParticleCullMixin {
    @Inject(method = "shouldCull", at = @At("HEAD"), cancellable=true, require = 0, remap = false)
    private void cosmos$keepVisible(CallbackInfoReturnable<Boolean> callbackInfoReturnable){
        if(SpaceSuitInputState.isViewActive()) {
            callbackInfoReturnable.setReturnValue(false);
        }
    }
}
