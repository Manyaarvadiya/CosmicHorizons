package net.distant.cosmos.mixins.client.light.entity;

import net.distant.cosmos.core.client.render.universe.light.runtime.SunLighting;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(EntityRenderer.class)
public abstract class EntityRendererSkyLightMixin {

    // entities get their sky light from our sun insted of vanillas
    @Inject(method = "getSkyLightLevel", at = @At("RETURN"), cancellable = true)
    private void cosmos$sunLightForEntities(Entity entity, BlockPos position, CallbackInfoReturnable<Integer> callbackInfoReturnable) {
        if(SunLighting.isActive()) callbackInfoReturnable.setReturnValue(SunLighting.entitySkyLight(entity));
    }
}
