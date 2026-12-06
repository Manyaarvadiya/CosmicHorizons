package net.distant.cosmos.core.world.function;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.util.KeyDispatchDataCodec;
import net.minecraft.world.level.levelgen.DensityFunction;

public class MoonCraterDensityFunction implements DensityFunction {
    public static final KeyDispatchDataCodec<MoonCraterDensityFunction> CODEC =
            KeyDispatchDataCodec.of(
                    RecordCodecBuilder.mapCodec(instance -> instance.group(
                            DensityFunction.HOLDER_HELPER_CODEC.fieldOf("input").forGetter(MoonCraterDensityFunction::getInput),
                            Codec.INT.fieldOf("range").forGetter(MoonCraterDensityFunction::getRange),
                            Codec.FLOAT.fieldOf("threshold").forGetter(MoonCraterDensityFunction::getThreshold)
                    ).apply(instance, MoonCraterDensityFunction::new))
            );

    private static final int INCREMENT = 4;

    private final DensityFunction input;
    private final int range;
    private final double sqRange;
    private final float threshold;

    public MoonCraterDensityFunction(DensityFunction input, int range, float threshold) {
        this.input = input;
        this.range = range;
        this.threshold = threshold;
        this.sqRange = range * range;
    }

    @Override
    public double compute(FunctionContext pos) {
        int sqDist = Integer.MAX_VALUE;

        int blockX = pos.blockX();
        int blockZ = pos.blockZ();

        for (int x = -range; x <= range; x++) {
            for (int z = -range; z <= range; z++) {
                int dist = x * x + z * z;
                if (dist > sqRange) continue;
                DensityFunction.SinglePointContext samplePos = new DensityFunction.SinglePointContext( blockX + x * INCREMENT, 0, blockZ + z * INCREMENT );
                if (input.compute(samplePos) >= threshold) {
                    sqDist = Math.min(sqDist, dist);
                }
            }
        }

        if (sqDist == Integer.MAX_VALUE) {
            return 0.0;
        } else  {
            return 1.0 - (double) sqDist / sqRange;
        }
    }

    @Override
    public void fillArray(double[] densities, ContextProvider provider) {
        provider.fillAllDirectly(densities, this);
    }

    @Override
    public DensityFunction mapAll(Visitor visitor) {
        return new MoonCraterDensityFunction(input.mapAll(visitor), range, threshold);
    }

    @Override
    public double minValue() {
        return 0.0;
    }

    @Override
    public double maxValue() {
        return 1.0;
    }

    public DensityFunction getInput() {
        return input;
    }

    public int getRange() {
        return range;
    }

    public float getThreshold() {
        return threshold;
    }

    @Override
    public KeyDispatchDataCodec<? extends DensityFunction> codec() {
        return CODEC;
    }
}
