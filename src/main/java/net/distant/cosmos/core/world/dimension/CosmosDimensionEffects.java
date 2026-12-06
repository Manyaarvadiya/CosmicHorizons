package net.distant.cosmos.core.world.dimension;

import net.distant.cosmos.CosmosMod;
import net.minecraft.client.renderer.DimensionSpecialEffects;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterDimensionSpecialEffectsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import javax.annotation.Nullable;

@Mod.EventBusSubscriber(bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class CosmosDimensionEffects {

    private static final String SPACE = "space";

    private CosmosDimensionEffects() {}

    @SubscribeEvent
    public static void registerDimensionSpecialEffects(RegisterDimensionSpecialEffectsEvent event) {
        event.register(id(SPACE), new SpaceEffects());
    }

    private static ResourceLocation id(String name) {
        return new ResourceLocation(CosmosMod.MODID, name);
    }

    private static final class SpaceEffects extends DimensionSpecialEffects {

        private SpaceEffects() {
            super(Float.NaN, true, SkyType.NONE, false, false);
        }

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
    }
}