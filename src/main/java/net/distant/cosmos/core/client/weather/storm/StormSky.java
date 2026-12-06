package net.distant.cosmos.core.client.weather.storm;

import net.distant.cosmos.core.weather.WeatherMath;
import net.distant.cosmos.core.client.render.universe.sky.SkySun;
import net.distant.cosmos.core.entity.weather.storm.StormEntity;
import net.distant.cosmos.core.weather.storm.StormLife;
import net.distant.cosmos.core.weather.storm.StormType;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import org.joml.Vector3f;

import java.util.List;

@OnlyIn(Dist.CLIENT)
// darkens and tints the sky when a storm is close
public final class StormSky {

    // sky cover is cloud deck brightness vs how dark the storm color gets, DEPTH and NIGHT_DEPTH
    // are the darkness, DAY_LOW / DAY_HIGH is the sun height window where day starts to count
    // the flash and fade ones are lightning brightening and the storm coming / going
    private static final double RANGE = 380.0;
    private static final float CEILING = 0.95f; // max sky cover a single funnel can add
    private static final float MIN_SIZE = 0.45f;
    private static final float PRESENCE_START = 0.15f;
    private static final float PRESENCE_SPAN = 0.6f;
    private static final float DEPTH = 0.09f; // how dark the storm color gets
    private static final float NIGHT_DEPTH=0.35f;
    private static final float DAY_LOW = -0.25f;
    private static final float DAY_HIGH = 0.3f;
    private static final float DECK_MID = 0.78f; // brightness of the cloud deck
    private static final float SKY_PULL = 0.95f;
    private static final float FLASH_RANGE = 220f;
    private static final float FLASH_TICKS = 8f;
    private static final float GAMMA = 1f / 2.2f; // linear to display color conversion
    private static final float FADE_OUT = 120f;
    private static final float FADE_IN = 25f;
    private static final float FADE_END = 0.02f;
    private static final double MAX_DT = 40.0; // longest step in ticks, so a lag spike doesnt jump the fade

    private static final Vector3f skyColor = new Vector3f();
    private static final Vector3f display = new Vector3f(); // same color corrected for display
    private static final Vector3f mix = new Vector3f();
    private static final Vector3f goal = new Vector3f();
    private static float blend; // how much of the sky is storm - 0 to 1, eased towards what the storms ask for
    private static float flashStrength; // lightning flash strength - 0 to 1
    private static float strike; // strongest bolt this frame before the blend scaling
    private static double lastClock;
    private static ClientLevel lastLevel;

    private StormSky() {}

    public static float blend() {
        return blend;
    }
    public static float flash() {
        return flashStrength;
    }

    public static Vector3f color() {
        return skyColor;
    }


    public static Vector3f display() {
        return display;
    }

    // pulls the sky color towards the storm
    public static Vector3f tint(Vector3f vanillaSkyColor) {
        if (blend <= 0f) return vanillaSkyColor;
        return vanillaSkyColor.lerp(display, blend * SKY_PULL);
    }

    // called every frame, from StormRenderHandler.render and from the atmosphere pass
    // the storms only say where the sky wants to be, blend walks there slowly. before it was set straight from the entities so the sky popped back to normal the moment the storm got out of tracking range
    public static void update(ClientLevel clientLevel,Vec3 camera, float partialTick) {
        double clock = clientLevel.getGameTime() + (double) partialTick;
        float deltaSeconds = 0f;
        if (clientLevel != lastLevel) {
            lastLevel = clientLevel;
            blend = 0f;
            skyColor.zero();
            display.zero();
        } else deltaSeconds = (float) Mth.clamp(clock - lastClock, 0.0, MAX_DT);
        lastClock = clock;
        // second call in the same frame (render handler + atmosphere pass), nothing moved so skip the entity scan
        if (deltaSeconds == 0f && blend > 0f) return;

        float target = measure(clientLevel, camera, partialTick);
        boolean idle = blend <= 0f;
        float rate = 1f - (float) Math.exp(-deltaSeconds / (target > blend ? FADE_IN : FADE_OUT));
        blend += (target - blend) * rate;

        if (target <= 0f && blend < FADE_END) {
            blend = 0f;
            flashStrength = 0f;
            skyColor.zero();
            display.zero();
            return;
        }
        // nothing worth keeping in color while the sky was still clear, so it starts on the storm color
        if (target > 0f) {
            if (idle) skyColor.set(goal);
            else skyColor.lerp(goal, rate);
        }
        // pow 1/2.2 = linear to display, same trick as in the shaders
        display.set((float) Math.pow(skyColor.x * DECK_MID, GAMMA), (float) Math.pow(skyColor.y * DECK_MID, GAMMA), (float) Math.pow(skyColor.z * DECK_MID, GAMMA));
        flashStrength = Mth.clamp(strike, 0f, 1f) * Math.min(1f, blend * 2f);
    }

    // what the storms around the camera ask of the sky right now - fills goal and strike, returns the blend it wants
    private static float measure(ClientLevel clientLevel, Vec3 camera, float partialTick) {
        strike = 0f;
        List<StormEntity> storms = StormVisual.active(clientLevel);
        if (storms.isEmpty()) return 0f;

        float gameTimeWithPartial = clientLevel.getGameTime() + partialTick;
        // clear = how much sky is still clear. every funnel multiplies it down so a lot of storms stack without ever going past 1
        float clear = 1f;
        float total = 0f;
        mix.zero();
        for (StormEntity storm : storms) {
            Vector3f stormTint = storm.tint();
            // divide the tint by its biggest channel so only the hue matters here, brightness comes from DEPTH
            float peak = Math.max(1f, Math.max(stormTint.x, Math.max(stormTint.y, stormTint.z)));
            for (int funnelIndex = 0; funnelIndex < storm.funnelCount(); funnelIndex++) {
                StormLife.State funnelLifeState = storm.funnelState(funnelIndex, gameTimeWithPartial);
                float presence = StormLife.smooth((funnelLifeState.reach() - PRESENCE_START) / PRESENCE_SPAN)*funnelLifeState.fade();
                if (presence <= 0f) continue;

                Vec3 funnelGroundPoint = storm.funnelBase(funnelIndex, partialTick);
                double offX = funnelGroundPoint.x - camera.x;
                double offZ = funnelGroundPoint.z-camera.z;
                float closeness = 1f - StormLife.smooth((float) (WeatherMath.horizontalDistance(offX, offZ) / RANGE));
                float size = Mth.clamp(storm.funnelType(funnelIndex).width() / StormType.TORNADO.width(), MIN_SIZE, 1f);
                float weight = presence * closeness * size;
                if(weight <= 0f) continue;

                clear *= 1f - weight * CEILING;
                mix.add(stormTint.x / peak * weight, stormTint.y / peak*weight, stormTint.z / peak * weight);
                total += weight;
            }
        }
        if (total <= 0f) return 0f;

        float sunHeight = SkySun.fresh() ? SkySun.toward().y : Mth.cos(clientLevel.getSunAngle(partialTick));
        float daylightFraction = StormLife.smooth((sunHeight - DAY_LOW) / (DAY_HIGH - DAY_LOW));
        goal.set(mix).div(total).mul(DEPTH * Mth.lerp(daylightFraction, NIGHT_DEPTH, 1f));

        // flash: strongest nearby bolt wins, fades over 8 ticks. scaled by blend in update so it only flashes under a storm
        for (Entity entity : clientLevel.entitiesForRendering()) {
            if (!(entity instanceof LightningBolt bolt)) continue;
            double distance = Math.sqrt(bolt.distanceToSqr(camera));
            if(distance > FLASH_RANGE) continue;
            float closeness = 1f - (float) (distance / FLASH_RANGE);
            strike = Math.max(strike, (1f - bolt.tickCount / FLASH_TICKS) * closeness);
        }
        return 1f - clear;
    }
}
