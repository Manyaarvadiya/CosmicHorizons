package net.distant.cosmos.mixins.client.light.level;

import net.distant.cosmos.core.client.render.universe.light.runtime.SunLighting;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.Direction;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ClientLevel.class)
public abstract class ClientLevelFaceShadeMixin {

    @Inject(method = "getShade(Lnet/minecraft/core/Direction;Z)F", at = @At("HEAD"), cancellable = true)
    private void cosmos$sunFaceShade(Direction direction, boolean vanillaShadeEnabled, CallbackInfoReturnable<Float> callbackInfoReturnable) {
        if (SunLighting.isActive()){
            callbackInfoReturnable.setReturnValue(SunLighting.blockFaceShade(direction, vanillaShadeEnabled));
        }
    }
}
