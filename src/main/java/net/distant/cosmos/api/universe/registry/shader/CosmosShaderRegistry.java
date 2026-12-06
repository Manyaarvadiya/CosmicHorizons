package net.distant.cosmos.api.universe.registry.shader;


import net.distant.cosmos.CosmosMod;
import net.soul.shade.api.manager.SoulShaderManager;
import net.soul.shade.api.shader.config.SoulShaderConfig;
import net.soul.shade.api.shader.core.SoulShader;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

// loads and keeps the shaders - anything asked before soul is ready gets queued and loaded later
// shaders are now loaded in cosmosshaders in registry now
public final class CosmosShaderRegistry {

    private static final Map<String, SoulShader> SHADERS = new ConcurrentHashMap<>();
    private static final Map<String, PendingLoad> PENDING = new LinkedHashMap<>(); // asked for before the shader manager was ready
    private static final Object PENDING_LOCK = new Object();

    private CosmosShaderRegistry(){
    }

    public static SoulShader loadSingle(String namespace, String name) {
        flushPending();

        String shaderKey=key(namespace, name);
        SoulShader existing= SHADERS.get(shaderKey);
        if (existing != null) {
            return existing;
        }

        if (!SoulShaderManager.getInstance().isInitialized()) {
            queuePending(shaderKey, namespace, name, null);
            CosmosMod.LOGGER.info("Queued shader " + shaderKey);
            return null;
        }

        try {
            SoulShader shader= SoulShaderManager.getInstance().loadSingle(namespace, name);
            SHADERS.put(shaderKey, shader);
            return shader;
        } catch (Exception loadFailure) {
            CosmosMod.LOGGER.error("Failed to load shader " + shaderKey, loadFailure);
            return null;
        }
    }

    public static SoulShader loadFromConfig(String namespace, String name, SoulShaderConfig config) {
        flushPending();

        String shaderKey = key(namespace, name);
        if(!SoulShaderManager.getInstance().isInitialized()) {
            queuePending(shaderKey, namespace, name, config);
            CosmosMod.LOGGER.info("Queued shader " + shaderKey);
            return null;
        }
        try {
            SoulShader shader=SoulShaderManager.getInstance().createShaderFromConfig(namespace, name, config);
            SHADERS.put(shaderKey, shader);
            return shader;
        } catch(Exception loadFailure){
            CosmosMod.LOGGER.error("Failed to load shader from config " + shaderKey, loadFailure);
            return null;
        }
    }

    public static SoulShader get(String namespace, String name){
        flushPending();
        return SHADERS.get(key(namespace, name));
    }

    public static void removeShader(String namespace, String name) {
        String shaderKey = key(namespace, name);
        SHADERS.remove(shaderKey);
        synchronized (PENDING_LOCK){
            PENDING.remove(shaderKey);
        }
        SoulShaderManager.removeShader(namespace, name);
    }
    public static void reloadAll() {
        flushPending();

        for (String shaderKey : SHADERS.keySet()){
            int sep = shaderKey.indexOf(':');
            if(sep < 0){
                continue;
            }
            String namespace = shaderKey.substring(0, sep);

            String name =shaderKey.substring(sep + 1);

            try {
                SoulShader reloaded = SoulShaderManager.getInstance().loadSingle(namespace, name);
                SHADERS.put(shaderKey, reloaded);
            } catch (Exception loadFailure) {
                CosmosMod.LOGGER.error("Failed to reload shader " + shaderKey, loadFailure);
            }
        }
    }

    // loads the queued ones once soul is initalised
    public static void flushPending(){
        if(PENDING.isEmpty()) {
            return;
        }
        if (!SoulShaderManager.getInstance().isInitialized()){
            return;
        }
        // checked again inside the lock
        List<PendingLoad> toLoad;

        synchronized (PENDING_LOCK) {
            if (PENDING.isEmpty()) {
                return;
            }
            toLoad=new ArrayList<>(PENDING.values());
            PENDING.clear();
        }
        for (PendingLoad pending : toLoad) {
            try {
                SoulShader shader = pending.config != null
                        ? SoulShaderManager.getInstance().createShaderFromConfig(pending.namespace, pending.name, pending.config)
                        : SoulShaderManager.getInstance().loadSingle(pending.namespace, pending.name);
                SHADERS.put(pending.key, shader);

                CosmosMod.LOGGER.info("Loaded queued shader " + pending.key);
            } catch (Exception loadFailure) {
                CosmosMod.LOGGER.error("Failed to load queued shader " + pending.key, loadFailure);
            }
        }
    }

    public static Set<String> registeredKeys() {
        return Set.copyOf(SHADERS.keySet());
    }

    public static Set<String> pendingKeys() {
        synchronized (PENDING_LOCK) {
            return Set.copyOf(PENDING.keySet());
        }
    }
    private static void queuePending(String shaderKey, String namespace, String name, SoulShaderConfig config) {
        synchronized (PENDING_LOCK) {
            PENDING.put(shaderKey, new PendingLoad(shaderKey, namespace, name, config));
        }
    }
    private static String key(String namespace, String name){
        return namespace + ":" + name;
    }
    private static final class PendingLoad {
        final String key;
        final String namespace;
        final String name;
        final SoulShaderConfig config;

        PendingLoad(String shaderKey, String namespace, String name, SoulShaderConfig config){
            this.key = shaderKey;
            this.namespace = namespace;
            this.name = name;
            this.config = config;
        }
    }
}