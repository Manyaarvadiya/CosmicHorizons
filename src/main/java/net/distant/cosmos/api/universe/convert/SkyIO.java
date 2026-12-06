package net.distant.cosmos.api.universe.convert;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import net.distant.cosmos.api.universe.data.sky.*;
import net.distant.cosmos.api.universe.data.weather.*;

public final class SkyIO {

    private SkyIO() {}

    public static Sky read(JsonObject json) {
        if (json == null) return null;
        Sky sky = new Sky();


        if (json.has("rotation")){
            JsonObject rot = json.getAsJsonObject("rotation");
            sky.skybox.planetRotation = Vec.v3(rot, "planet", sky.skybox.planetRotation);
            sky.skybox.ringRotation = Vec.v3(rot, "ring", sky.skybox.ringRotation);
        }

        if (json.has("skybox")) {
            JsonObject skyboxJson = json.getAsJsonObject("skybox");
            sky.skybox.rotation = Vec.v3(skyboxJson, "rotation", sky.skybox.rotation);
            sky.skybox.speed = Vec.v3(skyboxJson, "speed", sky.skybox.speed);
            sky.skybox.fade = skyboxJson.has("fade") ? SkyboxSettings.Fade.valueOf(skyboxJson.get("fade").getAsString()) : SkyboxSettings.Fade.NEVER;
            sky.skybox.meteors = skyboxJson.has("meteors") && skyboxJson.get("meteors").getAsBoolean();
        }

        if(json.has("atmosphere")) {
            JsonObject atmosphereJson = json.getAsJsonObject("atmosphere");
            SkyAtmosphere atmosphere = new SkyAtmosphere();
            atmosphere.dayColor = Vec.v3(atmosphereJson, "day", atmosphere.dayColor);
            atmosphere.nightColor = Vec.v3(atmosphereJson, "night", atmosphere.nightColor);
            atmosphere.glowColor = Vec.v3(atmosphereJson,"glow", atmosphere.glowColor);
            atmosphere.hazeColor = Vec.v3(atmosphereJson, "haze", atmosphere.hazeColor);
            atmosphere.density = atmosphereJson.has("density") ? atmosphereJson.get("density").getAsFloat() : atmosphere.density;
            sky.atmosphere = atmosphere;
        }

        if(json.has("bodies")) {
            for(var bodyJson : json.getAsJsonArray("bodies")) {
                sky.addBody(readBody(bodyJson.getAsJsonObject()));
            }
        }

        return sky;
    }

    private static SkyBody readBody(JsonObject json) {
        SkyBody body = new SkyBody(json.has("object") && !json.get("object").isJsonNull() ? json.get("object").getAsString() : null);
        body.scale = json.has("scale") ? json.get("scale").getAsFloat() : body.scale;
        body.phases = json.has("phases") ? Math.max(0, json.get("phases").getAsInt()) : body.phases;
        body.rotation = Vec.v3(json, "rotation", body.rotation);

        if (json.has("orbit")) {
            JsonObject orbit = json.getAsJsonObject("orbit");
            body.orbit.rotation = Vec.v3(orbit, "rotation", body.orbit.rotation);
            body.orbit.speed=Vec.v3(orbit, "speed", body.orbit.speed);
            body.orbit.distance=orbit.has("distance") ? orbit.get("distance").getAsFloat() : body.orbit.distance;
        }

        return body;
    }

    public static JsonObject write(Sky sky){
        JsonObject json = new JsonObject();

        JsonObject rot = new JsonObject();
        rot.add("planet", Vec.arr(sky.skybox.planetRotation));
        rot.add("ring",Vec.arr(sky.skybox.ringRotation));
        json.add("rotation", rot);

        JsonObject skyboxJson = new JsonObject();
        skyboxJson.add("rotation", Vec.arr(sky.skybox.rotation));
        skyboxJson.add("speed", Vec.arr(sky.skybox.speed));
        skyboxJson.addProperty("fade", sky.skybox.fade.name());
        skyboxJson.addProperty("meteors", sky.skybox.meteors);
        json.add("skybox", skyboxJson);

        if(sky.hasAtmosphere()){
            JsonObject atmosphereJson = new JsonObject();
            atmosphereJson.add("day", Vec.arr(sky.atmosphere.dayColor));
            atmosphereJson.add("night", Vec.arr(sky.atmosphere.nightColor));
            atmosphereJson.add("glow", Vec.arr(sky.atmosphere.glowColor));
            atmosphereJson.add("haze", Vec.arr(sky.atmosphere.hazeColor));
            atmosphereJson.addProperty("density", sky.atmosphere.density);
            json.add("atmosphere", atmosphereJson);
        }

        if(!sky.bodies.isEmpty()) {
            JsonArray bodies = new JsonArray();
            for(SkyBody body : sky.bodies) bodies.add(writeBody(body));
            json.add("bodies", bodies);
        }

        return json;
    }

    private static JsonObject writeBody(SkyBody body) {
        JsonObject json = new JsonObject();
        if(body.objectPath != null) json.addProperty("object", body.objectPath);
        json.addProperty("scale",body.scale);
        json.addProperty("phases", body.phases);
        json.add("rotation", Vec.arr(body.rotation));

        JsonObject orbit = new JsonObject();
        orbit.add("rotation", Vec.arr(body.orbit.rotation));
        orbit.add("speed", Vec.arr(body.orbit.speed));
        orbit.addProperty("distance", body.orbit.distance);
        json.add("orbit", orbit);

        return json;
    }
}