package net.distant.cosmos.core.client.render.universe.sky.atmosphere;

import net.distant.cosmos.core.client.render.universe.compat.DistantHorizonsCompat;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

@OnlyIn(Dist.CLIENT)
final class DistantHorizonsFogRange {

    private DistantHorizonsFogRange() {
    }

    static float fogDistance(float vanillaRenderDistanceBlocks){
        return fogDistance(vanillaRenderDistanceBlocks, false);
    }

    static float fogDistance(float vanillaRenderDistanceBlocks, boolean requireActiveThisFrame){
        if (!DistantHorizonsCompat.isLoaded()) return vanillaRenderDistanceBlocks;
        if (requireActiveThisFrame) {
            if (!DistantHorizonsCompat.hasActiveDepthThisFrame()) return vanillaRenderDistanceBlocks;
        } else if(!DistantHorizonsCompat.hasRenderedRecently()) {
            return vanillaRenderDistanceBlocks;
        }
        return Math.max(vanillaRenderDistanceBlocks, DistantHorizonsCompat.readConfiguredLodDistanceBlocks());
    }
}
