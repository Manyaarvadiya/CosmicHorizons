package net.distant.cosmos.mixins.client.panorama;

import net.distant.cosmos.api.universe.render.panorama.PanoramaEngine;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractWidget;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(AbstractWidget.class)
public abstract class AbstractWidgetMixin {

    @Shadow protected float alpha;

    @Inject(
            method = "render",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/components/AbstractWidget;renderWidget(Lnet/minecraft/client/gui/GuiGraphics;IIF)V")
    )
    private void cosmos$lowerAlpha(GuiGraphics graphics, int mouseX, int mouseY, float partialTick, CallbackInfo callbackInfo){
        if (!PanoramaEngine.isActive()) return;
        this.alpha = 0.4F;
    }

    @Inject(
            method = "render",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/components/AbstractWidget;renderWidget(Lnet/minecraft/client/gui/GuiGraphics;IIF)V", shift = At.Shift.AFTER)
    )
    private void cosmos$restoreAlpha(GuiGraphics graphics, int mouseX, int mouseY, float partialTick, CallbackInfo callbackInfo) {
        if (!PanoramaEngine.isActive()) return;
        this.alpha = 1.0F;
    }

    @Inject(method = "getFGColor", at = @At("RETURN"), cancellable = true, remap = false)
    private void cosmos$fullAlphaText(CallbackInfoReturnable<Integer> callbackInfoReturnable){
        if(!PanoramaEngine.isActive()) return;
        callbackInfoReturnable.setReturnValue(callbackInfoReturnable.getReturnValue() | 0xFF000000);
    }
}
