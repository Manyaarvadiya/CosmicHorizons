package net.distant.cosmos.api.universe.collision;

import net.soul.shade.api.shard.Color;
import org.joml.Matrix4f;
import org.joml.Vector3f;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;


public final class CosmosCollision {

    public static final String DEFAULT_RING_NAMESPACE = "cosmos";

    private static final List<CosmosCollisionHook> registeredCollisionHooks = new CopyOnWriteArrayList<>();

    private CosmosCollision(){}
    public static void register(CosmosCollisionHook collisionHook) {
        if(!registeredCollisionHooks.contains(collisionHook)) registeredCollisionHooks.add(collisionHook);
    }

    public static void unregister(CosmosCollisionHook collisionHook){
        registeredCollisionHooks.remove(collisionHook);
    }

    // firsthook
    public static CosmosCollisionHook entry() {
        for (int i = 0; i < registeredCollisionHooks.size(); i++){
            CosmosCollisionHook hook = registeredCollisionHooks.get(i);
            if(hook.handlesEntry()) return hook;
        }
        return null;
    }

    public static boolean cubical() {
        CosmosCollisionHook hook = entry();
        //no hook at all counts as cubical
        return hook == null || hook.cubical();
    }

    public static boolean drawEntryBounds(Vector3f position,
                                          float size,
                                          Color color,
                                          Matrix4f viewMatrix,
                                          Matrix4f projectionMatrix) {
        // stops at the first hook that really drew something
        for(int i=0; i < registeredCollisionHooks.size(); i++) {
            if (registeredCollisionHooks.get(i).drawEntryBounds(position,size, color, viewMatrix, projectionMatrix)) return true;
        }
        return false;
    }

    public static CosmosCollisionHook ringZone() {
        for(int i = 0; i < registeredCollisionHooks.size(); i++){
            CosmosCollisionHook hook = registeredCollisionHooks.get(i);
            if(hook.handlesRingZone()) return hook;
        }
        return null;
    }

    // first non null answer wins, otherwise the defaultone
    public static String ringShapeNamespace(String renderNamespace) {
        for (int i = 0; i < registeredCollisionHooks.size(); i++) {
            String answeredNamespace = registeredCollisionHooks.get(i).ringShapeNamespace(renderNamespace);
            if(answeredNamespace != null) return answeredNamespace;
        }
        return DEFAULT_RING_NAMESPACE;
    }
}