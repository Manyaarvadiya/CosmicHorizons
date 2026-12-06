package net.distant.cosmos.api.universe.convert;

import com.google.gson.JsonObject;
import net.distant.cosmos.api.universe.data.Defaults;
import net.distant.cosmos.api.universe.data.sky.Skybox;

public final class SkyboxIO {

    private SkyboxIO() {}

    public static Skybox read(JsonObject json) {
        Skybox skybox = new Skybox();
        if(json == null) return skybox;
        skybox.type = json.has("type")
                ? Skybox.Type.valueOf(json.get("type").getAsString())
                : Skybox.Type.GEN;
        skybox.shape = json.has("class")
                ? Skybox.Shape.valueOf(json.get("class").getAsString())
                : Skybox.Shape.CLASSIC;
        skybox.seed = json.has("seed") ? json.get("seed").getAsLong() : 0L;
        skybox.distance = json.has("distance") ? json.get("distance").getAsFloat() : Defaults.SKYBOX_DISTANCE;

        skybox.coreColor = Vec.v3(json, "core_color", null);
        skybox.middleColor=Vec.v3(json, "middle_color", null);
        skybox.edgeColor = Vec.v3(json, "edge_color", null);
        skybox.quasarColor=Vec.v3(json,"quasar_color", null);
        //added ability to have a custom skybox like u wont like ch
        if(json.has("path")) skybox.texturePath = json.get("path").getAsString();
        skybox.textureRotation = Vec.v3(json, "rotation", null);

        return skybox;
    }

    public static JsonObject write(Skybox skybox) {
        JsonObject json = new JsonObject();
        json.addProperty("type", skybox.type.name());
        json.addProperty("class", skybox.shape.name());
        json.addProperty("seed", skybox.seed);
        json.addProperty("distance", skybox.distance);

        if (skybox.coreColor != null) json.add("core_color", Vec.arr(skybox.coreColor));
        if(skybox.middleColor != null) json.add("middle_color",Vec.arr(skybox.middleColor));
        if(skybox.edgeColor != null) json.add("edge_color", Vec.arr(skybox.edgeColor));
        if(skybox.quasarColor != null) json.add("quasar_color", Vec.arr(skybox.quasarColor));
        if (skybox.texturePath != null) json.addProperty("path", skybox.texturePath);
        if(skybox.textureRotation != null) json.add("rotation", Vec.arr(skybox.textureRotation));

        return json;
    }
}
