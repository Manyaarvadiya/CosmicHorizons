package net.distant.cosmos.api.universe.convert;

import com.google.gson.JsonObject;
import net.distant.cosmos.api.universe.data.Defaults;
import net.distant.cosmos.api.universe.data.object.TextureSlots;

public final class TextureIO {

    private TextureIO() {}

    public static TextureSlots read(JsonObject textures, JsonObject emission) {
        TextureSlots slots = new TextureSlots();

        if (textures != null) {
            slots.albedo=str(textures, "albedo");
            slots.normal = str(textures, "normal");
            slots.specular = str(textures, "specular");
            slots.emissive = str(textures, "emissive");
            slots.flow = str(textures, "flow");
            slots.night = str(textures, "night");
        }

        if(emission != null){
            slots.emitDay = emission.has("day") && emission.get("day").getAsBoolean();
            slots.emitNight = emission.has("night") && emission.get("night").getAsBoolean();
            slots.emitStrength = emission.has("strength") ? emission.get("strength").getAsFloat() : Defaults.EMISSION_STRENGTH;
        }
        return slots;
    }

    private static String str(JsonObject json, String jsonKey){
        return json.has(jsonKey) ? json.get(jsonKey).getAsString() : null;
    }

    public static JsonObject writeTextures(TextureSlots slots) {
        JsonObject json = new JsonObject();
        // called albedo now
        if (slots.hasAlbedo()) json.addProperty("albedo", slots.albedo);
        if(slots.hasNormal()) json.addProperty("normal", slots.normal);
        if (slots.hasSpecular()) json.addProperty("specular", slots.specular);
        if (slots.hasEmissive()) json.addProperty("emissive", slots.emissive);
        if(slots.hasFlow()) json.addProperty("flow", slots.flow);
        if (slots.hasNight()) json.addProperty("night", slots.night);
        return json;
    }

    public static JsonObject writeEmission(TextureSlots slots){
        JsonObject json = new JsonObject();
        json.addProperty("day", slots.emitDay);
        json.addProperty("night", slots.emitNight);
        json.addProperty("strength", slots.emitStrength);
        return json;
    }
}
