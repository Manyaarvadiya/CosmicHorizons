package net.distant.cosmos.api.universe.registry.shader;

import net.distant.cosmos.CosmosMod;
import net.soul.shade.api.shader.core.SoulShader;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

// picks the shader variant for a namespce
// now falls back to cosmos and then to whatever is registered
public final class CosmosShaderManager {


    public static final String DEFAULT_NAMESPACE = "cosmos";

    private static final Map<String, Map<String, String>> VARIANTS = new ConcurrentHashMap<>(); // shader name -> namespace -> path
    private static final Map<String, SoulShader> RESOLVED = new ConcurrentHashMap<>(); // cache so it doesnt look it up every frame

    private CosmosShaderManager() {
    }

    public static void register(String shaderName, String namespace, String path) {
        Map<String, String> variants = VARIANTS.computeIfAbsent(shaderName, shaderKey -> new LinkedHashMap<>());
        synchronized (variants) {
            variants.put(namespace, path);
        }
        RESOLVED.remove(resolvedKey(shaderName, namespace));
    }

    public static void register(CosmosShader shader) {
        register(shader.key(), CosmosMod.MODID, shader.path());
    }

    public static SoulShader get(CosmosShader shader, String namespace) {
        return get(shader.key(), namespace);
    }

    public static SoulShader get(String shaderName, String namespace) {
        String resolvedKey = resolvedKey(shaderName, namespace);
        SoulShader cached = RESOLVED.get(resolvedKey);
        if(cached != null) return cached;

        Map<String, String> variants=VARIANTS.get(shaderName);
        if (variants == null) {
            CosmosMod.LOGGER.error("No shader registered under name " + shaderName);
            return null;
        }

        String path = variants.get(namespace);
        String usedNamespace = namespace;
        if(path == null) {
            path = variants.get(DEFAULT_NAMESPACE);
            usedNamespace = DEFAULT_NAMESPACE;
        }
        if(path == null) {
            Map.Entry<String, String> fallback = variants.entrySet().iterator().hasNext()
                    ? variants.entrySet().iterator().next()
                    : null;
            if (fallback == null) {
                CosmosMod.LOGGER.error("No shader variants available for " + shaderName);
                return null;
            }
            usedNamespace = fallback.getKey();
            path = fallback.getValue();
        }

        SoulShader shader = CosmosShaderRegistry.get(usedNamespace,path);
        if(shader == null) {
            shader = CosmosShaderRegistry.loadSingle(usedNamespace, path);
        }
        if(shader != null) {
            RESOLVED.put(resolvedKey, shader);
        }
        return shader;
    }

    public static boolean hasVariant(String shaderName, String namespace) {
        Map<String, String> variants =VARIANTS.get(shaderName);
        return variants != null && variants.containsKey(namespace);
    }

    public static Set<String> registeredNames() {
        return Set.copyOf(VARIANTS.keySet());
    }

    public static void clearResolved() {
        RESOLVED.clear();
    }
    private static String resolvedKey(String shaderName, String namespace) {
        return shaderName + "@" + namespace;
    }
}