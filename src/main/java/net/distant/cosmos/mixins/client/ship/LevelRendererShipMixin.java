package net.distant.cosmos.mixins.client.ship;

import net.distant.cosmos.core.suit.SpaceSuitMovement;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.core.BlockPos;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(LevelRenderer.class)
public abstract class LevelRendererShipMixin {

    @Shadow
    private ClientLevel level;

    @Inject(method = "isChunkCompiled", at = @At("HEAD"), cancellable = true, require = 0)
    private void cosmos$renderInSpace(BlockPos position, CallbackInfoReturnable<Boolean> callbackInfoReturnable) {
        if (this.level != null && SpaceSuitMovement.isInSpace(this.level)) callbackInfoReturnable.setReturnValue(true);
    }
}
