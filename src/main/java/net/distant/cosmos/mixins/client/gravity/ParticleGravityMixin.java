package net.distant.cosmos.mixins.client.gravity;

import net.distant.cosmos.core.util.CosmosGravity;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Particle.class)
public abstract class ParticleGravityMixin {
    @Shadow protected ClientLevel level;
    @Shadow protected float gravity;
    @Shadow protected double yd;

    @Unique private static ClientLevel cosmos$cachedLevel;
    @Unique private static long cosmos$cachedTime = Long.MIN_VALUE;
    @Unique private static double cosmos$cachedMultiplier = 1.0D;

    @Inject(method = "tick", at = @At("TAIL"))
    private void cosmos$tick(CallbackInfo callbackInfo) {
        if (this.gravity == 0f) return;

        ClientLevel level = this.level;
        if (level == null) return;

        long time = level.getGameTime();
        if (level != cosmos$cachedLevel || time != cosmos$cachedTime) {
            String dimId = level.dimension().location().toString();
            cosmos$cachedMultiplier = CosmosGravity.isCosmosDimensionId(dimId)
                    ? CosmosGravity.getMultiplierForDimension(dimId)
                    : 1.0D;
            cosmos$cachedLevel = level;
            cosmos$cachedTime = time;
        }

        double mult = cosmos$cachedMultiplier;
        if (mult == 1.0D) return;

        this.yd += 0.04 * this.gravity * (1.0 - mult);
    }
}
