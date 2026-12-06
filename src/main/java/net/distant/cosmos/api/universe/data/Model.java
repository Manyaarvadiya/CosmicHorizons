package net.distant.cosmos.api.universe.data;

import org.joml.Vector3f;

import java.util.LinkedHashMap;
import java.util.Map;

// higher documentation will be covered later when fix - making the editor
public class Model {

    public Vector3f position =new Vector3f();
    public Vector3f rotation = new Vector3f();
    public float scale=1f;

    // shard namespace - shape path, e.g. "cosmos" - "cosmos:shape/cube"
    private final Map<String, String> shards = new LinkedHashMap<>();
    public String shard(String namespace) {
        String shard = shards.get(namespace);
        return shard != null ? shard : shards.get("cosmos");
    }
    // now allwoed to change it per mod
    public void setShard(String namespace, String shape) {
        shards.put(namespace, shape);
    }

    public Map<String, String> shards(){
        return shards;
    }

    public boolean hasShards(){
        return !shards.isEmpty();
    }

    public Model position(float xValue, float yValue, float zValue) {
        position.set(xValue, yValue, zValue);
        return this;
    }

    public Model rotation(float xValue, float yValue, float zValue) {
        rotation.set(xValue, yValue, zValue);
        return this;
    }
    public Model scale(float scale) {
        this.scale = scale;
        return this;
    }
}
