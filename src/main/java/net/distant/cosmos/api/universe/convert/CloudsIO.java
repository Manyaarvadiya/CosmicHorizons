package net.distant.cosmos.api.universe.convert;

import com.google.gson.JsonObject;
import net.distant.cosmos.api.universe.data.Defaults;
import net.distant.cosmos.api.universe.data.object.Clouds;
public final class CloudsIO {


    private CloudsIO() {}

    public static Clouds read(JsonObject json){
        if(json == null) return null;
        Clouds clouds = new Clouds();
        clouds.density = json.has("density") ? json.get("density").getAsFloat() : Defaults.CLOUDS_DENSITY;
        clouds.size = json.has("size") ? json.get("size").getAsFloat() : Defaults.CLOUDS_SIZE;
        clouds.speed= json.has("speed") ? json.get("speed").getAsFloat() : Defaults.CLOUDS_SPEED;
        clouds.wind = json.has("wind") ? json.get("wind").getAsFloat() : Defaults.CLOUDS_WIND;
        clouds.morph = json.has("morph") ? json.get("morph").getAsFloat() : Defaults.CLOUDS_MORPH;
        clouds.color = Vec.v4(json, "color", clouds.color);
        return clouds;
    }

    public static JsonObject write(Clouds clouds) {
        JsonObject json = new JsonObject();
        json.addProperty("density", clouds.density);
        json.addProperty("size", clouds.size);
        json.addProperty("speed", clouds.speed);
        json.addProperty("wind", clouds.wind);
        json.addProperty("morph",clouds.morph);
        json.add("color", Vec.arr(clouds.color));
        return json;
    }
}
