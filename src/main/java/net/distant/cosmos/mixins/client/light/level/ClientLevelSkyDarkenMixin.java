package net.distant.cosmos.mixins.client.light.level;


import net.distant.cosmos.core.client.render.universe.light.runtime.SunLighting;
import net.minecraft.client.multiplayer.ClientLevel;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ClientLevel.class)
public abstract class ClientLevelSkyDarkenMixin {

    // vanilla dims the sky with its own day night cycle, we dont want that when the sun is ours
    @Inject(method = "getSkyDarken", at = @At("RETURN"), cancellable = true)
    private void cosmos$fullSkyBrightness(float partialTick, CallbackInfoReturnable<Float> callbackInfoReturnable){
        if(SunLighting.isActive()) callbackInfoReturnable.setReturnValue(1.0F);
    }
}
