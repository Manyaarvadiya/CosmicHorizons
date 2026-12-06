package net.distant.cosmos.core.world.dimension.planet;

import net.minecraft.client.renderer.DimensionSpecialEffects;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterDimensionSpecialEffectsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import javax.annotation.Nullable;

@Mod.EventBusSubscriber(bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public class Mars {

    private static final float GLOW_RED = 0.40f;
    private static final float GLOW_GREEN = 0.72f;
    private static final float GLOW_BLUE = 1.0f;
    private static final float GLOW_STRENGTH = 1.0f;

    private static final double DUSK_RED = 0.55;
    private static final double DUSK_GREEN = 0.78;
    private static final double DUSK_BLUE = 1.0;
    private static final double DUSK_BLEND = 0.5;

    private static final float[] glow = new float[4];

    @SubscribeEvent
    public static void registerDimensionSpecialEffects(RegisterDimensionSpecialEffectsEvent event) {
        DimensionSpecialEffects marsEffect = new DimensionSpecialEffects(
                Float.NaN,
                true,
                DimensionSpecialEffects.SkyType.NORMAL,
                false,
                false
        ) {

            @Override
            public Vec3 getBrightnessDependentFogColor(Vec3 color, float sunHeight) {
                // just eyed the values, could be better honestly
                double red = sunHeight * 0.94 + 0.06;
                double green = sunHeight * 0.94 + 0.06;
                double blue = sunHeight * 0.91 + 0.09;
                double blend = (1.0 - Math.abs(sunHeight * 2.0 - 1.0)) * DUSK_BLEND;

                // leping helps a lot
                return new Vec3(
                        Mth.lerp(blend, color.x * red, DUSK_RED * red),
                        Mth.lerp(blend, color.y * green, DUSK_GREEN * green),
                        Mth.lerp(blend, color.z * blue, DUSK_BLUE * blue));
            }

            @Override
            public boolean isFoggyAt(int x, int y) {
                return false;
            }

            @Override
            @Nullable
            public float[] getSunriseColor(float timeOfDay, float partialTicks) {
                float height = Mth.cos(timeOfDay * Mth.TWO_PI);
                if (height < -0.4f || height > 0.4f) return null;

                float t = height / 0.4f * 0.5f + 0.5f;
                float fade = 1.0f - (1.0f - Mth.sin(t * Mth.PI)) * 0.99f;

                glow[0] = GLOW_RED;
                glow[1] = GLOW_GREEN;
                glow[2] = GLOW_BLUE;
                glow[3] = fade * GLOW_STRENGTH;
                return glow;
            }
        };

        event.register(new ResourceLocation("cosmos:mars"), marsEffect);
    }
}