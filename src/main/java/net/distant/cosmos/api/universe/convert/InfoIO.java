package net.distant.cosmos.api.universe.convert;

import com.google.gson.JsonObject;
import com.google.gson.JsonPrimitive;
import net.distant.cosmos.api.universe.data.Info;

public final class InfoIO {

    // useless for now
    private InfoIO() {}

    public static Info read(JsonObject json) {
        Info parsedInfo = new Info();
        if(json == null) return parsedInfo;
        for (String fieldName : json.keySet()) {
            parsedInfo.set(fieldName.trim(), json.get(fieldName).getAsString());
        }
        return parsedInfo;
    }

    public static JsonObject write(Info infoToWrite) {
        JsonObject json = new JsonObject();
        infoToWrite.fields().forEach((fieldName, fieldValue) -> json.add(fieldName, new JsonPrimitive(fieldValue)));
        return json;
    }
}
