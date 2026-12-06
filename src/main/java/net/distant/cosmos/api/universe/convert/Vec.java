package net.distant.cosmos.api.universe.convert;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import org.joml.Vector2f;
import org.joml.Vector3f;
import org.joml.Vector4f;

// custom vector converter to take in arrays
public final class Vec {

    private Vec(){}

    public static Vector3f v3(JsonObject json, String jsonKey, Vector3f fallback) {
        if (!json.has(jsonKey)) return fallback == null ? null : new Vector3f(fallback);
        JsonArray src= json.getAsJsonArray(jsonKey);
        return new Vector3f(src.get(0).getAsFloat(), src.get(1).getAsFloat(), src.get(2).getAsFloat());
    }

    public static Vector4f v4(JsonObject json, String jsonKey, Vector4f fallback) {
        if(!json.has(jsonKey)) return fallback == null ? null : new Vector4f(fallback);
        JsonArray src = json.getAsJsonArray(jsonKey);
        return new Vector4f(src.get(0).getAsFloat(), src.get(1).getAsFloat(), src.get(2).getAsFloat(), src.get(3).getAsFloat());
    }
    public static Vector2f v2(JsonObject json, String jsonKey, Vector2f fallback) {
        if (!json.has(jsonKey)) return fallback == null ? null : new Vector2f(fallback);
        JsonArray src = json.getAsJsonArray(jsonKey);
        return new Vector2f(src.get(0).getAsFloat(), src.get(1).getAsFloat());
    }

    public static JsonArray arr(Vector3f vector) {
        JsonArray leftoverStuff = new JsonArray();
        leftoverStuff.add(vector.x); leftoverStuff.add(vector.y); leftoverStuff.add(vector.z);
        return leftoverStuff;
    }

    public static JsonArray arr(Vector4f vector) {
        JsonArray leftoverStuff = new JsonArray();
        leftoverStuff.add(vector.x); leftoverStuff.add(vector.y); leftoverStuff.add(vector.z); leftoverStuff.add(vector.w);
        return leftoverStuff;
    }


    public static JsonArray arr(Vector2f vector) {
        JsonArray leftoverStuff = new JsonArray();
        leftoverStuff.add(vector.x); leftoverStuff.add(vector.y);
        return leftoverStuff;
    }
}
