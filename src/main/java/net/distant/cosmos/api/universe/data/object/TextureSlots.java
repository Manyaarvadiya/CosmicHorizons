package net.distant.cosmos.api.universe.data.object;

import net.distant.cosmos.api.universe.data.Defaults;

// higher documentation will be covered later when fix - making the editor
public class TextureSlots {
    // self explanatory
    public String albedo;
    public String normal;
    public String specular;
    public String emissive;
    public String flow; // vector rg map used to show flowing gas on gasgiants
    public String night; // blend map

    public boolean emitDay = false; // gives the day side a bloom
    public boolean emitNight = false; // allows for emissive night like city lights
    public float emitStrength = Defaults.EMISSION_STRENGTH; // for day side only
    public boolean hasAlbedo() {
        return albedo != null;
    }

    public boolean hasNormal() {
        return normal != null;
    }

    public boolean hasSpecular() {
        return specular != null;
    }

    public boolean hasEmissive() {
        return emissive != null;
    }

    public boolean hasFlow(){
        return flow != null;
    }

    public boolean hasNight() {
        return night != null;
    }

    public boolean emits() {
        return emitDay || emitNight;
    }
}
