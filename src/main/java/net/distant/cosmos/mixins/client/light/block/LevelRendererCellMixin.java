package net.distant.cosmos.mixins.client.light.block;

import net.distant.cosmos.core.client.render.universe.light.runtime.SunLighting;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockAndTintGetter;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(LevelRenderer.class)
public abstract class LevelRendererCellMixin {

    // runs after vanilla so it gets vanilla's packed light as input, we just tweak whatever it spits out
    @Inject(
            method = "getLightColor(Lnet/minecraft/world/level/BlockAndTintGetter;Lnet/minecraft/core/BlockPos;)I",
            at = @At("RETURN"),
            cancellable = true
    )
    private static void cosmos$sunForCellRenderers(BlockAndTintGetter blockReaderLevel, BlockPos position, CallbackInfoReturnable<Integer> callbackInfoReturnable) {
        if(SunLighting.isActive()) {
            callbackInfoReturnable.setReturnValue(SunLighting.cellLight(callbackInfoReturnable.getReturnValueI(), position.getX(), position.getY(), position.getZ()));
        }
    }
}
