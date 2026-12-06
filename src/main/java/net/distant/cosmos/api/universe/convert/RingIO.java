package net.distant.cosmos.api.universe.convert;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import net.distant.cosmos.api.universe.data.Defaults;
import net.distant.cosmos.api.universe.data.object.Ring;

import java.util.ArrayList;
import java.util.List;

public final class RingIO {

    private RingIO() {}

    public static List<Ring> readAll(JsonObject json) {
        List<Ring> rings = new ArrayList<>();
        if (json == null || !json.has("rings")) return rings;
        for(com.google.gson.JsonElement ringJson : json.getAsJsonArray("rings")){
            rings.add(read(ringJson.getAsJsonObject()));
        }
        return rings;
    }

    public static Ring read(JsonObject json){
        Ring ring = new Ring();
        ring.name= json.has("name") ? json.get("name").getAsString() : ring.name;
        ring.rotation=Vec.v3(json, "rotation", ring.rotation);
        ring.scale = Vec.v2(json, "scale", ring.scale);
        ring.texture = json.has("texture") ? json.get("texture").getAsString() : null;

        if (json.has("particle")) {
            JsonObject particleJson = json.getAsJsonObject("particle");
            ring.particleCount = particleJson.has("count") ? particleJson.get("count").getAsInt() : Defaults.RING_PARTICLE_COUNT;
            ring.particleSize = particleJson.has("size") ? particleJson.get("size").getAsFloat() : Defaults.RING_PARTICLE_SIZE;

            ring.particleHeight = particleJson.has("height") ? particleJson.get("height").getAsFloat() : Defaults.RING_PARTICLE_HEIGHT;
            ring.particleLod = particleJson.has("lod") ? particleJson.get("lod").getAsFloat() : Defaults.RING_PARTICLE_LOD;
            ring.particleTexture = particleJson.has("texture") ? particleJson.get("texture").getAsString() : null;
        }

        return ring;
    }

    public static JsonArray writeAll(List<Ring> rings){
        JsonArray ringsJson = new JsonArray();
        for (Ring ring : rings) ringsJson.add(write(ring));
        return ringsJson;
    }

    public static JsonObject write(Ring ring){
        JsonObject json = new JsonObject();
        json.addProperty("name", ring.name);
        json.add("rotation", Vec.arr(ring.rotation));
        json.add("scale", Vec.arr(ring.scale));
        if(ring.texture != null) json.addProperty("texture",ring.texture);
        JsonObject particle = new JsonObject();
        particle.addProperty("count", ring.particleCount);
        particle.addProperty("size", ring.particleSize);
        particle.addProperty("height", ring.particleHeight);
        particle.addProperty("lod", ring.particleLod);
        if(ring.particleTexture != null) particle.addProperty("texture", ring.particleTexture);
        json.add("particle", particle);

        return json;
    }
}
