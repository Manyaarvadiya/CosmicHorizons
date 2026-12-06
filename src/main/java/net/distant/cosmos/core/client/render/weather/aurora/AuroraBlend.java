package net.distant.cosmos.core.client.render.weather.aurora;

import net.distant.cosmos.core.weather.WeatherMath;
import net.distant.cosmos.api.universe.data.weather.Aurora;
import net.minecraft.client.Minecraft;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;

public final class AuroraBlend {

    private static final float FADE_SECONDS =1.5f;
    private static final float MAX_STEP_SECONDS =0.1f;
    private static final float CUTOFF = 0.002f;
    private static final long DAY_TICKS = 24000L;
    private static final long DAYS_BETWEEN = 3L;

    private float blend;
    private long lastNanos = -1L;
    private Aurora checkedAurora;
    private Holder<Biome> checkedBiome;
    private boolean checkedInside;

    public float update(Aurora aurora,float visibility) {
        long nowNanos = System.nanoTime();
        float step = lastNanos < 0L ? 0f : Math.min((nowNanos - lastNanos)*1.0e-9f, MAX_STEP_SECONDS);
        lastNanos = nowNanos;

        float target = auroraDay() && inBiome(aurora) ? Mth.clamp(visibility, 0f, 1f) : 0f;
        blend += (target - blend) * (1f-(float) Math.exp(-step / FADE_SECONDS));
        if (target == 0f && blend < CUTOFF) blend = 0f;
        return WeatherMath.smoothstep(blend);
    }

    public void reset() {
        blend = 0f;
        lastNanos = -1L;
        checkedAurora = null;
        checkedBiome = null;
    }

    private boolean inBiome(Aurora aurora) {
        if (aurora.biomes.isEmpty()) return true;

        Minecraft minecraft = Minecraft.getInstance();
        Level currentLevel = minecraft.level;
        if (currentLevel == null || minecraft.player == null) return false;

        Holder<Biome> biome = currentLevel.getBiome(minecraft.player.blockPosition());
        if (biome == checkedBiome && aurora == checkedAurora) return checkedInside;

        String biomeId=biome.unwrapKey().map(biomeKey -> biomeKey.location().toString()).orElse("");
        checkedAurora = aurora;
        checkedBiome = biome;
        checkedInside = matches(aurora, biome, biomeId);
        return checkedInside;
    }

    private boolean auroraDay() {
        Level currentLevel = Minecraft.getInstance().level;
        if (currentLevel == null) return false;

        return (currentLevel.getDayTime() / DAY_TICKS) % DAYS_BETWEEN == 0L;
    }

    private static boolean matches(Aurora aurora, Holder<Biome> biome, String biomeId) {
        for (String entry : aurora.biomes){
            if(entry.startsWith("#")) {
                ResourceLocation biomeTagId = ResourceLocation.tryParse(entry.substring(1));
                if(biomeTagId != null && biome.is(TagKey.create(Registries.BIOME, biomeTagId))) return true;
            }else if (entry.equals(biomeId)) {
                return true;
            }
        }
        return false;
    }
}