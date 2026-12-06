package net.distant.cosmos.core.client.render.universe.sky.atmosphere;

import net.distant.cosmos.CosmosCompat;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

import java.lang.reflect.Method;

// the terrain fog used to end at the vanilla render distance, with distant horizons everything past that is lod terrain and got painted over with full fog.
// the api is read by name so cosmos has no dependency on it, anything missing just falls back to the vanilla distance
@OnlyIn(Dist.CLIENT)
final class DistantHorizonsFogRange {

    private static final String DH_API_DELAYED = "com.seibel.distanthorizons.api.DhApi$Delayed";
    private static final long REFRESH_NANOS = 500_000_000L;

    private static long lastReadNanos;
    private static float cachedLodDistanceBlocks;
    private static boolean apiBroken;

    private DistantHorizonsFogRange() {
    }

    static float fogDistance(float vanillaRenderDistanceBlocks) {
        if (!CosmosCompat.DistantHorizons || apiBroken) return vanillaRenderDistanceBlocks;

        long nowNanos = System.nanoTime();
        if (nowNanos - lastReadNanos > REFRESH_NANOS) {
            lastReadNanos = nowNanos;
            cachedLodDistanceBlocks = readLodDistanceBlocks();
        }
        return Math.max(vanillaRenderDistanceBlocks, cachedLodDistanceBlocks);
    }

    // 0 when dh has no config yet (before its init) or has rendering switched off
    private static float readLodDistanceBlocks() {
        try {
            Object configs = Class.forName(DH_API_DELAYED).getField("configs").get(null);
            if (configs == null) return 0f;

            Object graphicsConfig = call(configs, "graphics");
            Object renderingEnabled = call(call(graphicsConfig, "renderingEnabled"), "getValue");
            if (Boolean.FALSE.equals(renderingEnabled)) return 0f;

            Object lodChunkRadius = call(call(graphicsConfig, "chunkRenderDistance"), "getValue");
            return lodChunkRadius instanceof Number radiusChunks ? radiusChunks.floatValue() * 16f : 0f;
        } catch (ClassNotFoundException | NoSuchFieldException notThere) {
            apiBroken = true;
            return 0f;
        } catch (ReflectiveOperationException | RuntimeException wrongShape) {
            apiBroken = true;
            return 0f;
        }
    }

    // walks the type and its interfaces for a public declaring class, the impl classes of dh are not always public
    private static Object call(Object target, String methodName) throws ReflectiveOperationException {
        Method found = findPublicMethod(target.getClass(), methodName);
        if (found == null) throw new NoSuchMethodException(methodName);
        return found.invoke(target);
    }

    private static Method findPublicMethod(Class<?> type, String methodName) {
        if (type == null) return null;

        if (java.lang.reflect.Modifier.isPublic(type.getModifiers())) {
            try {
                return type.getMethod(methodName);
            } catch (NoSuchMethodException ignored) {
            }
        }
        for (Class<?> implemented : type.getInterfaces()) {
            Method fromInterface = findPublicMethod(implemented, methodName);
            if (fromInterface != null) return fromInterface;
        }
        return findPublicMethod(type.getSuperclass(), methodName);
    }
}
