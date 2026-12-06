package net.distant.cosmos.api.universe.convert;

import com.google.gson.JsonObject;
import net.distant.cosmos.api.universe.data.Defaults;
import net.distant.cosmos.api.universe.data.object.Atmosphere;
public final class AtmosphereIO {

    private AtmosphereIO(){}

    public static Atmosphere read(JsonObject json){
        if(json == null) return null;
        Atmosphere atmosphere = new Atmosphere();
        atmosphere.falloff = json.has("falloff") ? json.get("falloff").getAsFloat() : Defaults.ATMOSPHERE_FALLOFF;
        atmosphere.scatter = json.has("scatter") ? json.get("scatter").getAsFloat() : Defaults.ATMOSPHERE_SCATTER;

        atmosphere.thickness = json.has("thickness") ? json.get("thickness").getAsFloat() : Defaults.ATMOSPHERE_THICKNESS;
        atmosphere.wavelength = Vec.v3(json, "wavelength", atmosphere.wavelength);
        return atmosphere;
    }

    public static JsonObject write(Atmosphere atmosphere) {
        JsonObject json = new JsonObject();
        json.addProperty("falloff", atmosphere.falloff);
        json.addProperty("scatter", atmosphere.scatter);
        json.addProperty("thickness",atmosphere.thickness);
        json.add("wavelength", Vec.arr(atmosphere.wavelength));
        return json;
    }
}
