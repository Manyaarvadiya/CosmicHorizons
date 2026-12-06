package net.distant.cosmos.core.registry;

import net.distant.cosmos.core.world.feature.MoonSpikesFeature;
import net.distant.cosmos.core.world.feature.RandomlyOpenedBubblesFeature;
import net.distant.cosmos.core.world.feature.RotatedSpikesFeature;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.configurations.DripstoneClusterConfiguration;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.RegistryObject;

public class CosmosFeatures {
    public static final DeferredRegister<Feature<?>> FEATURES =
            DeferredRegister.create(Registries.FEATURE, "cosmos");

    public static final RegistryObject<Feature<DripstoneClusterConfiguration>> MOON_SPIKES =
            FEATURES.register("moon_spikes", () -> new MoonSpikesFeature(DripstoneClusterConfiguration.CODEC));

    public static final RegistryObject<Feature<NoneFeatureConfiguration>> RANDOMLY_OPENED_BUBBLES =
            FEATURES.register("randomly_opened_bubbles", () -> new RandomlyOpenedBubblesFeature(NoneFeatureConfiguration.CODEC));

    public static final RegistryObject<Feature<NoneFeatureConfiguration>> ROTATED_SPIKES_FEATURE =
            FEATURES.register("rotated_spikes", () -> new RotatedSpikesFeature(NoneFeatureConfiguration.CODEC));

    public static void register(IEventBus bus) {
        FEATURES.register(bus);
    }
}
