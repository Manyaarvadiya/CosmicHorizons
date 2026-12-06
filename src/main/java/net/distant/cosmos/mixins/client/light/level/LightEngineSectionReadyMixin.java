package net.distant.cosmos.mixins.client.light.level;

import net.distant.cosmos.core.client.render.universe.light.runtime.SunLighting;
import net.minecraft.client.Minecraft;
import net.minecraft.core.SectionPos;
import net.minecraft.world.level.lighting.LevelLightEngine;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(LevelLightEngine.class)
public abstract class LightEngineSectionReadyMixin {

    // found lightOnInSection by digging through how vanilla decides when a chunk is ready to render
    // only says a section is ready once vanilla agrees AND our sun light is done there too
    @Inject(method = "lightOnInSection", at = @At("RETURN"), cancellable = true)
    private void cosmos$waitForSunLight(SectionPos position, CallbackInfoReturnable<Boolean> callbackInfoReturnable) {
        if (!callbackInfoReturnable.getReturnValueZ()) return;
        // only the main thread gets our check, other threads just take vanilla answer
        if(!Minecraft.getInstance().isSameThread()) return;
        if(SunLighting.isActive() && !SunLighting.isSectionLit(position)) callbackInfoReturnable.setReturnValue(false);
    }
}
