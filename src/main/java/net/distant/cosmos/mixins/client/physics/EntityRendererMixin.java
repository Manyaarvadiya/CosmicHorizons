package net.distant.cosmos.mixins.client.physics;

import net.distant.cosmos.core.item.ThrowableItem;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(EntityRenderer.class)
public abstract class EntityRendererMixin {

    @Inject(
            method = "shouldRender(Lnet/minecraft/world/entity/Entity;Lnet/minecraft/client/renderer/culling/Frustum;DDD)Z",
            at = @At("HEAD"),
            cancellable = true
    )
    private void cosmos$shouldRender(Entity entity, Frustum frustum, double cameraX, double cameraY, double cameraZ,
                                     CallbackInfoReturnable<Boolean> callbackInfoReturnable) {
        if (entity instanceof ItemEntity ie && ie.getItem().getItem() instanceof ThrowableItem) {
            callbackInfoReturnable.setReturnValue(true);
        }
    }
}
