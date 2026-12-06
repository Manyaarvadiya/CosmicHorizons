package net.distant.cosmos.mixins.client.light.compat;

import net.distant.cosmos.core.client.render.universe.light.compat.EmbeddiumQuadLight;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

// pseudo + string target = skipped when embeddium is not installed, no dependency on it. quad and out are coerced to Object for the same reason
@Pseudo
@Mixin(targets = "me.jellysquid.mods.sodium.client.model.light.smooth.SmoothLightPipeline", remap = false)
public abstract class EmbeddiumSmoothLightMixin {

    @Inject(method = "calculate", at = @At("RETURN"), remap = false, require = 0)
    private void cosmos$sunLightQuad(@Coerce Object quad, BlockPos position, @Coerce Object out, Direction cullFace, Direction lightFace, boolean shade, CallbackInfo callbackInfo) {
        EmbeddiumQuadLight.apply(this, quad, position, out, lightFace);
    }
}
