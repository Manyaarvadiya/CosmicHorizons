package net.distant.cosmos.core.world.dimension.planet;

import net.minecraft.client.renderer.DimensionSpecialEffects;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterDimensionSpecialEffectsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import javax.annotation.Nullable;

@Mod.EventBusSubscriber(bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public class Moon {

    @SubscribeEvent
    public static void registerDimensionSpecialEffects(RegisterDimensionSpecialEffectsEvent event) {
        DimensionSpecialEffects moonEffect = new DimensionSpecialEffects(
                Float.NaN,
                true,
                DimensionSpecialEffects.SkyType.NONE,
                false,
                false
        ) {

            @Override
            public Vec3 getBrightnessDependentFogColor(Vec3 color, float sunHeight) {
                return Vec3.ZERO;
            }

            @Override
            public boolean isFoggyAt(int x, int y) {
                return false;
            }

            @Override
            @Nullable
            public float[] getSunriseColor(float timeOfDay, float partialTicks) {
                return null;
            }
        };

        event.register(new ResourceLocation("cosmos:moon"), moonEffect);
    }
}