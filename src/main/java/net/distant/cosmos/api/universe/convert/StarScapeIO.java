package net.distant.cosmos.api.universe.convert;

import com.google.gson.JsonObject;
import net.distant.cosmos.api.universe.data.Defaults;
import net.distant.cosmos.api.universe.data.StarScape;

public final class StarScapeIO {
    private StarScapeIO() {}


    public static StarScape read(JsonObject json) {
        String name = json.get("name").getAsString();
        StarScape starScape = new StarScape(name);

        if(json.has("dimension")){
            JsonObject dim = json.getAsJsonObject("dimension");
            starScape.dimensionId = dim.has("id") ? dim.get("id").getAsString() : null;
            starScape.dimensionGravity = dim.has("gravity") ? dim.get("gravity").getAsFloat() : Defaults.DIMENSION_GRAVITY;
        }

        if (json.has("skybox")) {
            starScape.skybox = SkyboxIO.read(json.getAsJsonObject("skybox"));
        }

        starScape.lightColor = Vec.v3(json, "light_color", Defaults.LIGHT_COLOR);

        return starScape;
    }

    public static JsonObject write(StarScape starScape) {
        JsonObject json = new JsonObject();
        json.addProperty("name", starScape.name);

        JsonObject dim = new JsonObject();
        if (starScape.dimensionId != null) dim.addProperty("id", starScape.dimensionId);
        dim.addProperty("gravity", starScape.dimensionGravity);
        json.add("dimension", dim);

        if(starScape.skybox != null) json.add("skybox", SkyboxIO.write(starScape.skybox));

        json.add("light_color", Vec.arr(starScape.lightColor));

        return json;
    }
}
