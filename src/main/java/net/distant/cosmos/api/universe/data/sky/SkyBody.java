package net.distant.cosmos.api.universe.data.sky;

import net.distant.cosmos.api.universe.data.Defaults;
import org.joml.Vector3f;

// higher documentation will be covered later when fix - making the editor
public class SkyBody {

    public String objectPath; // reference from its own system, others are not allowed
    public float scale = Defaults.SKY_BODY_SCALE; //object scale
    public int phases = Defaults.SKY_BODY_PHASES; // if something like moon
    public Vector3f rotation = new Vector3f(); // object rotation
    public Orbit orbit = new Orbit();
    public SkyBody(){}

    public SkyBody(String objectPath) {
        this.objectPath = objectPath;
    }

    public boolean hasPhases(){
        return phases > 0;
    }
}