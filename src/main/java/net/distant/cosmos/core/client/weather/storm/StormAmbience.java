package net.distant.cosmos.core.client.weather.storm;

import net.distant.cosmos.core.weather.WeatherMath;
import static net.distant.cosmos.core.weather.WeatherMath.TAU;
import net.distant.cosmos.core.registry.CosmosParticles;
import net.distant.cosmos.core.entity.weather.storm.StormEntity;
import net.distant.cosmos.core.weather.storm.StormLife;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleEngine;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;


final class StormAmbience {

    // dust and mist near a funnel. blocks unless it says COUNT, that one is per tick and scaled by closeness
    private static final double DUST_RANGE = 160.0;
    private static final double DUST_SPREAD = 18.0; // how wide around the player the dust spawns
    private static final double DUST_HEIGHT = 9.0;
    private static final double DUST_INWARD = 0.35;
    private static final float DUST_COUNT = 4f;
    private static final float DUST_GROUND = 0.35f; // how much of the ground color goes into the dust
    private static final float DUST_TONE = 0.55f;
    private static final float MIST_COUNT = 1.5f;
    private static final double MIST_NEAR = 8.0;
    private static final double MIST_SPAN = 40.0; // how much further out it can spawn
    private static final double MIST_HEIGHT = 12.0;
    private static final double MIST_SPEED = 0.5;

    private StormAmbience() {}

    // picks the funnel with the highest presence * closeness, everything below is based on that one
    static void drift(ClientLevel clientLevel, RandomSource random, StormEntity storm, StormVisual visual, Vec3 camera, float density) {
        float currentGameTime = clientLevel.getGameTime();
        int nearIdx = -1;
        float strength = 0f;

        for (int i = 0; i < storm.funnelCount(); i++) {
            StormLife.State life = storm.funnelState(i, currentGameTime);
            float presence = StormLife.smooth((life.reach() - 0.3f) / 0.5f) * life.fade();
            Vec3 funnelBaseAt = storm.funnelBase(i, 0f);
            double deltaX = funnelBaseAt.x - camera.x;
            double deltaZ = funnelBaseAt.z - camera.z;
            float closeness = 1f - StormLife.smooth((float) (WeatherMath.horizontalDistance(deltaX, deltaZ) / DUST_RANGE));
            if(presence * closeness <= strength) continue;
            strength = presence * closeness;
            nearIdx=i;
        }
        if (nearIdx < 0) return;

        Vec3 funnelGroundPoint = storm.funnelBase(nearIdx, 0f);
        Vector3f tint = storm.tint();
        Vector3f ground = visual.ground[nearIdx];
        float peak = Math.max(1f,Math.max(tint.x, Math.max(tint.y, tint.z)));
        float red = Mth.lerp(DUST_GROUND, tint.x / peak, ground.x) * DUST_TONE;
        float green = Mth.lerp(DUST_GROUND, tint.y / peak, ground.y) * DUST_TONE;
        float blue = Mth.lerp(DUST_GROUND, tint.z / peak, ground.z) * DUST_TONE;

        ParticleEngine engine = Minecraft.getInstance().particleEngine;
        int particleCount = (int) (DUST_COUNT * strength * density + random.nextFloat());

        for (int particleIndex = 0; particleIndex < particleCount; particleIndex++) {
            double sampleX = camera.x + (random.nextDouble() - 0.5)*2.0 * DUST_SPREAD;
            double sampleY = camera.y + (random.nextDouble() - 0.3) * DUST_HEIGHT;
            double sampleZ = camera.z + (random.nextDouble() - 0.5) * 2.0 * DUST_SPREAD;
            BlockPos position = BlockPos.containing(sampleX, sampleY, sampleZ);
            if (!clientLevel.getBlockState(position).isAir() || !clientLevel.canSeeSky(position)) continue;

            // (-rz, rx) is the sideways direction around the core, so the dust circles the storm. the inward part pulls it in a bit
            // canSeeSky + isAir above: no particles inside caves or buildings
            double fromCoreX = sampleX - funnelGroundPoint.x;
            double fromCoreZ = sampleZ - funnelGroundPoint.z;
            double reach = Math.max(WeatherMath.horizontalDistance(fromCoreX, fromCoreZ), 1.0);
            double speed = (0.12 + strength * 0.4) * (0.7+random.nextDouble() * 0.6);
            double inward = speed * DUST_INWARD;

            Particle dust = engine.createParticle(CosmosParticles.STORM_DUST.get(), sampleX, sampleY, sampleZ,
                    -fromCoreZ / reach * speed - fromCoreX / reach * inward + (random.nextDouble() - 0.5) * 0.04,
                    (random.nextDouble() - 0.4) * 0.05,
                    fromCoreX / reach * speed - fromCoreZ / reach * inward + (random.nextDouble() - 0.5) * 0.04);
            if(dust == null) continue;
            float shadeFactor = 0.7f + random.nextFloat() * 0.3f;
            dust.setColor(red * shadeFactor, green * shadeFactor, blue * shadeFactor);
        }
        mist(clientLevel, random, engine, funnelGroundPoint, camera, strength, density);
    }

    // mist in the color of the storm sky
    private static void mist(ClientLevel clientLevel, RandomSource random, ParticleEngine engine, Vec3 funnelGroundPoint, Vec3 camera, float strength, float density) {
        if(StormSky.blend() <= 0f) return;
        Vector3f deck = StormSky.display();
        int particleCount = (int) (MIST_COUNT * strength * density + random.nextFloat());

        for (int particleIndex = 0; particleIndex < particleCount; particleIndex++) {
            double angle = random.nextDouble() * TAU;
            double distance = MIST_NEAR + Math.sqrt(random.nextDouble()) * MIST_SPAN;
            double sampleX = camera.x + Math.cos(angle) * distance;
            double sampleZ = camera.z + Math.sin(angle) * distance;
            double sampleY = camera.y - 2.0 + random.nextDouble() * random.nextDouble() * MIST_HEIGHT;
            BlockPos position = BlockPos.containing(sampleX, sampleY, sampleZ);
            if (!clientLevel.getBlockState(position).isAir() || !clientLevel.canSeeSky(position)) continue;

            double fromCoreX = sampleX - funnelGroundPoint.x;
            double fromCoreZ = sampleZ - funnelGroundPoint.z;
            double reach = Math.max(WeatherMath.horizontalDistance(fromCoreX, fromCoreZ), 1.0);
            double speed = (0.04 + strength * 0.12) * MIST_SPEED * (0.7 + random.nextDouble() * 0.6);

            Particle puff = engine.createParticle(CosmosParticles.STORM_MIST.get(), sampleX, sampleY, sampleZ,
                    -fromCoreZ / reach*speed - fromCoreX / reach * speed * DUST_INWARD,
                    (random.nextDouble() - 0.5) * 0.01,
                    fromCoreX / reach * speed - fromCoreZ / reach * speed*DUST_INWARD);
            if(puff == null) continue;
            float shadeFactor = 0.85f + random.nextFloat() * 0.15f;
            puff.setColor(deck.x * shadeFactor, deck.y * shadeFactor, deck.z * shadeFactor);
        }
    }
}
