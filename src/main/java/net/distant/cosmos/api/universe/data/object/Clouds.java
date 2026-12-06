package net.distant.cosmos.api.universe.data.object;

import net.distant.cosmos.api.universe.data.Defaults;
import org.joml.Vector4f;

// higher documentation will be covered later when fix - making the editor
public class Clouds {

    public float density = Defaults.CLOUDS_DENSITY; // how rare the clouds are
    public float size = Defaults.CLOUDS_SIZE; // mid size of the clouds
    public float speed = Defaults.CLOUDS_SPEED; // animation speed / how fast the clouds rotate around
    public float wind = Defaults.CLOUDS_WIND; // consider it a horizontal stretch to imitate fast moving winds of a planet
    public float morph = Defaults.CLOUDS_MORPH; // how quickly the clouds change shape
    public Vector4f color = new Vector4f(Defaults.CLOUDS_COLOR); // rgba color of the clouds - alpha changes transparency
}
