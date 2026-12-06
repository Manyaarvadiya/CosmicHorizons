package net.distant.cosmos.core.client.render.universe.light.runtime;

import it.unimi.dsi.fastutil.ints.Int2ObjectOpenHashMap;
import net.distant.cosmos.api.universe.light.LightField;
import net.distant.cosmos.api.universe.light.LightSettings;
import net.distant.cosmos.core.client.render.universe.light.minecraft.EntitySunSampler;
import net.minecraft.Util;
import net.minecraft.world.entity.Entity;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

@OnlyIn(Dist.CLIENT)
final class EntityLightSmoother {
    // cleanup runs once every 512 calls, 511 is the mask for that
    private static final int CLEANUP_MASK = 511;
    private static final long EXPIRY_MS = 5000L;
    private static final Int2ObjectOpenHashMap<State> STATES = new Int2ObjectOpenHashMap<>();
    private static int calls;

    private static final class State {
        float current;
        float target;
        long tick = Long.MIN_VALUE;
        long lastMs;
        boolean initialized;
    }

    private EntityLightSmoother() {
    }

    // without this entities pop between lit and dark the moment they step under a block
    static float sunFraction(Entity entity, LightField field) {
        long rightNow = Util.getMillis();
        int entityId = entity.getId();
        // system.out.println(entId);
        State smoothBoi = STATES.get(entityId);
        if (smoothBoi == null) {
            smoothBoi = new State();
            STATES.put(entityId, smoothBoi);
        }

        long currentGameTick=entity.level().getGameTime();
        // only resample once per game tick, the smoothing below runs every frame
        if(smoothBoi.tick != currentGameTick){
            smoothBoi.target = EntitySunSampler.sample(field, entity);
            smoothBoi.tick = currentGameTick;
            if (!smoothBoi.initialized){
                smoothBoi.current = smoothBoi.target;
                smoothBoi.initialized = true;
            }
        }

        if(smoothBoi.lastMs != 0L){
            float secondsPassed = (rightNow - smoothBoi.lastMs) / 1000.0F;
            // exponential smoothing, frame rate independant so it feels the same at 30 and 240 fps
            float smoothingFraction = 1.0F - (float) Math.exp(-secondsPassed / Math.max(0.001F, LightSettings.entitySmoothingSeconds));
            smoothBoi.current += (smoothBoi.target - smoothBoi.current) * smoothingFraction;
        }
        smoothBoi.lastMs=rightNow;


        // drop entities we havent seen in 5s so the map doesnt grow forever
        if((++calls & CLEANUP_MASK) == 0) STATES.values().removeIf(staleState -> rightNow - staleState.lastMs > EXPIRY_MS);
        return smoothBoi.current;
    }
    static void clear() {
        STATES.clear();
    }
}
