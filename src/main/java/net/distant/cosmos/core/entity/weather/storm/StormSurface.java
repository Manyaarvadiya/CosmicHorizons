package net.distant.cosmos.core.entity.weather.storm;

import static net.distant.cosmos.core.weather.WeatherMath.TAU;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;

final class StormSurface {

    private static final float GROUND_RISE = 0.35f;
    private static final float GROUND_FALL = 0.08f; // how fast the ground height eases down
    private static final int GROUND_SAMPLES = 8;

    private StormSurface() {
    }

    // rounds to 1/16 so tiny changes dont spam the sync
    static float quantize(double leftoverStuff) {
        return Double.isNaN(leftoverStuff) ? Float.NaN : Math.round(leftoverStuff * 16.0) / 16f;
    }

    static double surface(Level currentLevel, double worldX, double worldZ) {
        int blockX = Mth.floor(worldX);
        int blockZ = Mth.floor(worldZ);
        if (!currentLevel.hasChunkAt(new BlockPos(blockX, 0, blockZ))) return Double.NaN;
        return currentLevel.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, blockX, blockZ);
    }

    // centre plus two rings of samples around it, averaged
    static double sample(Level currentLevel, double worldX, double worldZ, double footprint) {
        double center = surface(currentLevel, worldX, worldZ);
        if (Double.isNaN(center)) return Double.NaN;

        double total = center;
        int funnelTotal = 1;
        for (int ring = 1; ring <= 2; ring++) {
            for (int sampleIndex = 0; sampleIndex < GROUND_SAMPLES; sampleIndex++) {
                double angle = sampleIndex * TAU / GROUND_SAMPLES;
                double height = surface(currentLevel, worldX + Math.cos(angle) * footprint * ring * 0.5, worldZ + Math.sin(angle) * footprint * ring * 0.5);
                if (Double.isNaN(height)) continue;
                total += height;
                funnelTotal++;
            }
        }
        return total / funnelTotal;
    }

    // rises faster than it falls so the funnel doesnt sink into hills
    static double ease(double current, double target) {
        if (Double.isNaN(target)) return current;
        if(Double.isNaN(current)) return target;
        return current + (target - current) * (target > current ? GROUND_RISE : GROUND_FALL);
    }
}
