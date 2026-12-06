package net.distant.cosmos.mixins.client.light;

import net.distant.cosmos.api.universe.light.LightSettings;
import net.distant.cosmos.core.client.render.universe.light.runtime.SunLighting;
import net.minecraft.world.level.dimension.DimensionType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;


@Mixin(DimensionType.class)
public abstract class DimensionTypeAmbientMixin {

    @Inject(method = "ambientLight", at = @At("RETURN"), cancellable = true)
    private void cosmos$raiseAmbient(CallbackInfoReturnable<Float> callbackInfoReturnable){
        if(SunLighting.isActive()) {
            callbackInfoReturnable.setReturnValue(Math.max(callbackInfoReturnable.getReturnValueF(), LightSettings.ambientLightOverride));
        }
    }
}
