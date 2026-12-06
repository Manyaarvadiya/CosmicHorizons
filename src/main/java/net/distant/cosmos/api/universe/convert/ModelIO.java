package net.distant.cosmos.api.universe.convert;

import com.google.gson.JsonObject;
import net.distant.cosmos.api.universe.data.Defaults;
import net.distant.cosmos.api.universe.data.Model;

import java.util.Map;

public final class ModelIO {

    private ModelIO() {}

    public static Model read(JsonObject json) {
        Model model = new Model();
        if(json == null) return model;

        model.position = Vec.v3(json, "position", model.position);
        model.rotation = Vec.v3(json, "rotation", model.rotation);
        model.scale = json.has("scale") ? json.get("scale").getAsFloat() : Defaults.MODEL_SCALE;

        // this now works for other addons too
        if (json.has("shard")) {
            JsonObject shard = json.getAsJsonObject("shard");
            for (Map.Entry<String, com.google.gson.JsonElement> shardEntry : shard.entrySet()) {
                model.setShard(shardEntry.getKey(), shardEntry.getValue().getAsString());
            }
        }

        return model;
    }

    public static JsonObject write(Model model) {
        JsonObject json = new JsonObject();
        json.add("position", Vec.arr(model.position));
        json.add("rotation", Vec.arr(model.rotation));
        json.addProperty("scale", model.scale);

        if(model.hasShards()) {
            JsonObject shard = new JsonObject();
            model.shards().forEach(shard::addProperty);
            json.add("shard", shard);
        }

        return json;
    }
}
