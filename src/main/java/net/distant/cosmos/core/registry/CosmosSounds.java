package net.distant.cosmos.core.registry;

import net.distant.cosmos.CosmosMod;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public final class CosmosSounds {

    public static final DeferredRegister<SoundEvent> SOUNDS = DeferredRegister.create(ForgeRegistries.SOUND_EVENTS, CosmosMod.MODID);

    public static final RegistryObject<SoundEvent> SPACE_MUSIC = SOUNDS.register("space_music", () -> event("space_music"));

    public static final SoundEvent STORM_WIND = event("storm_wind");

    private CosmosSounds() {}

    private static SoundEvent event(String name) {
        return SoundEvent.createVariableRangeEvent(new ResourceLocation(CosmosMod.MODID, name));
    }
}