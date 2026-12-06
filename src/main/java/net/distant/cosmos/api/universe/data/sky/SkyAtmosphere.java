package net.distant.cosmos.api.universe.data.sky;

import net.distant.cosmos.api.universe.data.Defaults;
import org.joml.Vector3f;

// higher documentation will be covered later when fix - making the editor
public class SkyAtmosphere {
    // self explanatory names honestly
    public Vector3f dayColor=new Vector3f(Defaults.SKY_ATMOSPHERE_DAY);
    public Vector3f nightColor = new Vector3f(Defaults.SKY_ATMOSPHERE_NIGHT);
    public Vector3f glowColor = new Vector3f(Defaults.SKY_ATMOSPHERE_GLOW);
    public Vector3f hazeColor =new Vector3f(Defaults.SKY_ATMOSPHERE_HAZE);
    public float density = Defaults.SKY_ATMOSPHERE_DENSITY; // doesnt even do anything unless you focus hard
}
