package net.distant.cosmos.core.registry;

import com.mojang.serialization.Codec;
import net.distant.cosmos.core.world.function.MoonCraterDensityFunction;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.levelgen.DensityFunction;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.RegistryObject;

public class CosmosDensityFunctions {
    public static final DeferredRegister<Codec<? extends DensityFunction>> DENSITY_FUNCTIONS =
            DeferredRegister.create(Registries.DENSITY_FUNCTION_TYPE, "cosmos");

    public static final RegistryObject<Codec<MoonCraterDensityFunction>> MOON_CRATER =
            DENSITY_FUNCTIONS.register("moon_crater", () -> MoonCraterDensityFunction.CODEC.codec());

    public static void register(IEventBus bus) {
        DENSITY_FUNCTIONS.register(bus);
    }
}