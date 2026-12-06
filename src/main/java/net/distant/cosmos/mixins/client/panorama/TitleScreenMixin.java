package net.distant.cosmos.mixins.client.panorama;

import net.distant.cosmos.api.universe.render.panorama.PanoramaEngine;
import net.distant.cosmos.core.client.gui.AddonsPanel;
import net.distant.cosmos.core.client.gui.IconButton;
import net.distant.cosmos.core.client.render.panorama.PanoramaRenderer;
import net.distant.cosmos.mixins.client.accessor.ScreenAccessor;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(TitleScreen.class)
public class TitleScreenMixin {

    @Inject(method = "init", at = @At("TAIL"))
    private void cosmos$addCosmosWidgets(CallbackInfo callbackInfo) {
        if (!PanoramaEngine.hasAny()) return;

        TitleScreen self = (TitleScreen)(Object) this;
        ScreenAccessor accessor = (ScreenAccessor) self;

        int logoX=self.width - IconButton.SIZE - 8;
        int logoY=8;
        accessor.cosmos$invokeAddRenderableWidget(new IconButton(
                logoX, logoY,
                new ResourceLocation("cosmos", "textures/gui/cosmos.png"),
                Component.literal("Cosmic Horizons"),
                PanoramaEngine::toggleHome
        ));


        int panelX = AddonsPanel.LEFT_PADDING;
        int panelY = (self.height - AddonsPanel.HEIGHT) / 2 + AddonsPanel.Y_OFFSET;
        accessor.cosmos$invokeAddRenderableWidget(new AddonsPanel(panelX, panelY));

        int iconX = AddonsPanel.iconX(panelX);
        for (int i = 0; i < AddonsPanel.addonCount(); i++) {
            accessor.cosmos$invokeAddRenderableWidget(
                    new AddonsPanel.IconWidget(iconX, AddonsPanel.rowY(panelY, i), AddonsPanel.addon(i)));
        }
    }

    @Redirect(method = "render", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/renderer/PanoramaRenderer;render(FF)V"))
    private void cosmos$redirectVanillaPanorama(net.minecraft.client.renderer.PanoramaRenderer renderer,
                                                float partialTick, float alpha) {
        if (PanoramaEngine.isActive()) {
            PanoramaRenderer.renderScene();
        } else {
            renderer.render(partialTick, alpha);
        }
    }
}
