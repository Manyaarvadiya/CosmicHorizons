package net.distant.cosmos.core.physics;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public final class VelocityMemory {

    public record Velocity(float velocityX, float velocityY, float velocityZ) {

        public static final Velocity ZERO = new Velocity(0f, 0f, 0f);
    }
    // last velocity by entity id
    private static final Map<Integer, Velocity> LAST = new ConcurrentHashMap<>();


    private VelocityMemory() {}


    public static Velocity get(int itemEntityId) {
        return LAST.getOrDefault(itemEntityId, Velocity.ZERO);
    }

    public static void put(int itemEntityId,double velocityX, double velocityY, double velocityZ) {
        LAST.put(itemEntityId, new Velocity((float) velocityX, (float) velocityY, (float) velocityZ));
    }

    public static void reset(int itemEntityId) {
        LAST.put(itemEntityId, Velocity.ZERO);
    }

    public static void forget(int itemEntityId) {
        LAST.remove(itemEntityId);
    }
}
