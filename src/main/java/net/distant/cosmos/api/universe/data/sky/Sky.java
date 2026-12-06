package net.distant.cosmos.api.universe.data.sky;

import net.distant.cosmos.api.universe.data.weather.Weather;

import java.util.ArrayList;
import java.util.List;

// higher documentation will be covered later when fix - making the editor
// stores everything about the sky
public class Sky {

    public SkyboxSettings skybox = new SkyboxSettings();
    public SkyAtmosphere atmosphere;
    public Weather weather = new Weather();
    public final List<SkyBody> bodies = new ArrayList<>();

    public Sky addBody(SkyBody skyBody){
        bodies.add(skyBody);
        return this;
    }

    public boolean hasAtmosphere() {
        return atmosphere != null;
    }

    public boolean hasWeather() {
        return weather != null && !weather.isEmpty();
    }
}
