package net.distant.cosmos.core.client.sound;

import net.distant.cosmos.CosmosMod;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.Sound;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.client.sounds.SoundManager;
import net.minecraft.client.sounds.WeighedSoundEvents;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundSource;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.sound.PlaySoundEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = CosmosMod.MODID, value = Dist.CLIENT)
public class CosmosClientSoundMuffler {

    private static final float MUFFLE_VOLUME = 0.088f; // volume everything plays at in space

    // biome check is better
    private static boolean isInSpaceBiome(){
        Minecraft client = Minecraft.getInstance();
        if (client.level == null || client.player == null) return false;
        // gets the biome key of the biome at the players feet
        ResourceLocation biome = client.level.getBiome(client.player.blockPosition()).unwrapKey()
                .map(biomeKey -> biomeKey.location())
                .orElse(null);
        return new ResourceLocation(CosmosMod.MODID, "space").equals(biome);
    }


    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onPlaySound(PlaySoundEvent event) {
        if (!isInSpaceBiome()) return;

        SoundInstance original = event.getOriginalSound();

        event.setSound(new SoundInstance(){
            @Override public ResourceLocation getLocation() { return original.getLocation(); }
            @Override public WeighedSoundEvents resolve(SoundManager mgr) { return original.resolve(mgr); }
            @Override public Sound getSound(){ return original.getSound(); }
            @Override public SoundSource getSource(){ return original.getSource(); }
            @Override public boolean isLooping() { return original.isLooping(); }
            @Override public boolean isRelative() { return original.isRelative(); }
            @Override public int getDelay() { return original.getDelay(); }
            @Override public float getVolume() { return MUFFLE_VOLUME; }
            @Override public float getPitch() { return 1.0f; }
            @Override public double getX() { return original.getX(); }
            @Override public double getY() { return original.getY(); }
            @Override public double getZ() { return original.getZ(); }
            @Override public Attenuation getAttenuation() { return original.getAttenuation(); }
        });
    }
}