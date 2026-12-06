package net.distant.cosmos.api.universe.registry.post;

import net.distant.cosmos.CosmosMod;
import net.soul.shade.api.manager.SoulPostShaderManager;
import net.soul.shade.api.shader.config.SoulPostShaderConfig;
import net.soul.shade.api.shader.post.SoulPostShader;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

// same as the shader registry but for post shaders
public final class CosmosPostShaderRegistry {

    private static final Map<String, SoulPostShader> SHADERS = new ConcurrentHashMap<>();
    private static final Map<String, PendingLoad> PENDING =new LinkedHashMap<>();
    private static final Object PENDING_LOCK = new Object();

    private CosmosPostShaderRegistry() {
    }

    public static SoulPostShader loadSingle(String namespace,String name) {
        flushPending();
        String shaderKey = key(namespace, name);
        SoulPostShader had = SHADERS.get(shaderKey);
        if (had != null) {
            return had;
        }
        // manager not ready yet, so queue it and flushPending retries on the next call
        if(!SoulPostShaderManager.getInstance().isInitialized()) {
            queuePending(shaderKey, namespace, name, null);
            CosmosMod.LOGGER.info("Queued post shader " + shaderKey);
            return null;
        }
        try {
            SoulPostShader shader = SoulPostShaderManager.getInstance().loadSingle(namespace, name);
            SHADERS.put(shaderKey, shader);
            return shader;
        } catch(Exception loadFailure) {
            CosmosMod.LOGGER.error("Failed to load post shader " + shaderKey, loadFailure);
            return null;
        }
    }

    public static SoulPostShader loadFromConfig(String namespace, String name, SoulPostShaderConfig config){
        flushPending();

        String shaderKey = key(namespace, name);
        if(!SoulPostShaderManager.getInstance().isInitialized()) {
            queuePending(shaderKey, namespace,name, config);
            CosmosMod.LOGGER.info("Queued post shader " + shaderKey);
            return null;
        }
        try {
            SoulPostShader shader = SoulPostShaderManager.getInstance().createShaderFromConfig(namespace, name, config);
            SHADERS.put(shaderKey, shader);
            return shader;
        } catch(Exception loadFailure) {
            CosmosMod.LOGGER.error("Failed to load post shader from config " + shaderKey, loadFailure);
            return null;
        }
    }

    public static SoulPostShader get(String namespace,String name){
        flushPending();
        return SHADERS.get(key(namespace, name));
    }

    public static void removeShader(String namespace, String name) {
        String shaderKey= key(namespace, name);
        SHADERS.remove(shaderKey);
        synchronized (PENDING_LOCK){
            PENDING.remove(shaderKey);
        }
        SoulPostShaderManager.removeShader(namespace, name);
    }

    public static void reloadAll() {
        flushPending();
        for (String shaderKey : SHADERS.keySet()){
            // key is namespace:name so split on the first colon
            int colon = shaderKey.indexOf(':');
            if(colon < 0) continue;
            String namespace = shaderKey.substring(0, colon);
            String name = shaderKey.substring(colon + 1);
            try {
                SoulPostShader fresh = SoulPostShaderManager.getInstance().loadSingle(namespace, name);
                SHADERS.put(shaderKey, fresh);
            } catch (Exception loadFailure) {
                CosmosMod.LOGGER.error("Failed to reload post shader " + shaderKey, loadFailure);
            }
        }
    }

    public static void flushPending() {
        if (PENDING.isEmpty()) {
            return;
        }
        if (!SoulPostShaderManager.getInstance().isInitialized()) {
            return;
        }
        List<PendingLoad> queue;
        synchronized (PENDING_LOCK){
            // check again inside the lock, another thread could have flushed already
            if (PENDING.isEmpty()) return;
            queue= new ArrayList<>(PENDING.values());
            PENDING.clear();
        }
        for (PendingLoad pendingLoad : queue) {
            try {
                SoulPostShader shader = pendingLoad.config != null
                        ? SoulPostShaderManager.getInstance().createShaderFromConfig(pendingLoad.namespace, pendingLoad.name, pendingLoad.config)
                        : SoulPostShaderManager.getInstance().loadSingle(pendingLoad.namespace, pendingLoad.name);
                SHADERS.put(pendingLoad.key, shader);
                CosmosMod.LOGGER.info("Loaded queued post shader " + pendingLoad.key);
            } catch(Exception loadFailure) {
                CosmosMod.LOGGER.error("Failed to load queued post shader " + pendingLoad.key, loadFailure);
            }
        }
    }

    public static Set<String> registeredKeys(){
        return Set.copyOf(SHADERS.keySet());
    }

    public static Set<String> pendingKeys(){
        synchronized (PENDING_LOCK){
            return Set.copyOf(PENDING.keySet());
        }
    }

    private static void queuePending(String shaderKey, String namespace, String name, SoulPostShaderConfig config) {
        synchronized (PENDING_LOCK) {
            PENDING.put(shaderKey, new PendingLoad(shaderKey, namespace, name, config));
        }
    }

    private static String key(String namespace, String name) {
        return namespace + ":" + name;
    }

    private static final class PendingLoad {
        final String key;
        final String namespace;
        final String name;
        final SoulPostShaderConfig config;

        PendingLoad(String shaderKey, String namespace, String name, SoulPostShaderConfig config){
            this.key = shaderKey;
            this.namespace = namespace;
            this.name = name;
            this.config = config;
        }
    }
}