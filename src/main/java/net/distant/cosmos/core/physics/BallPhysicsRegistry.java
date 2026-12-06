package net.distant.cosmos.core.physics;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public final class BallPhysicsRegistry {

    // entity id -> physics. server and client each have their own map. concurrent cuz packets and ticks hit them from diffrent threads
    private static final Map<Integer, BallPhysics> ENTRIES  = new ConcurrentHashMap<>();
    private static final Map<Integer, BallPhysics> CLIENT_ENTRIES = new ConcurrentHashMap<>();

    private BallPhysicsRegistry() {}

    public static BallPhysics getOrCreate(int itemEntityId) {
        return ENTRIES.computeIfAbsent(itemEntityId, missingEntityId -> new BallPhysics());
    }

    public static BallPhysics get(int itemEntityId) {
        return ENTRIES.get(itemEntityId);
    }

    public static void remove(int itemEntityId) {
        ENTRIES.remove(itemEntityId);
    }
    public static Map<Integer,BallPhysics> all() {
        return ENTRIES;
    }

    public static BallPhysics clientGetOrCreate(int itemEntityId) {
        return CLIENT_ENTRIES.computeIfAbsent(itemEntityId, missingEntityId -> new BallPhysics());
    }

    public static BallPhysics clientGet(int itemEntityId) {
        return CLIENT_ENTRIES.get(itemEntityId);
    }

    public static void clientRemove(int itemEntityId) {
        CLIENT_ENTRIES.remove(itemEntityId);
    }
    public static Map<Integer, BallPhysics> clientAll() {
        return CLIENT_ENTRIES;
    }
}