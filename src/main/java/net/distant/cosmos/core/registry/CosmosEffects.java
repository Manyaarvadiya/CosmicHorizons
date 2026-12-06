package net.distant.cosmos.core.registry;

import net.distant.cosmos.CosmosMod;
import net.distant.cosmos.core.effect.AnoxiaEffect;
import net.distant.cosmos.core.effect.ScorchedEffect;
import net.minecraft.world.effect.MobEffect;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public final class CosmosEffects {
    public static final DeferredRegister<MobEffect> EFFECTS =
            DeferredRegister.create(ForgeRegistries.MOB_EFFECTS, CosmosMod.MODID);

    public static final RegistryObject<MobEffect> ANOXIA = EFFECTS.register("anoxia", AnoxiaEffect::new);
    public static final RegistryObject<MobEffect> SCORCHED = EFFECTS.register("scorched", ScorchedEffect::new);

    private CosmosEffects() {}
}
