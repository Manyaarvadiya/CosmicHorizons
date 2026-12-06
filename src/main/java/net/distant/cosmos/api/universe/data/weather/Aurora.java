package net.distant.cosmos.api.universe.data.weather;

import net.distant.cosmos.api.universe.data.Defaults;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;

// higher documentation will be covered later when fix - making the editor
public class Aurora {

    // gradient colors of a single cell of aurora
    public Vector3f top = new Vector3f(Defaults.AURORA_TOP);
    public Vector3f upper = new Vector3f(Defaults.AURORA_UPPER);
    public Vector3f mid=new Vector3f(Defaults.AURORA_MID);
    public Vector3f bottom = new Vector3f(Defaults.AURORA_BOTTOM);
    // the intensity of the top gradients
    public float gradient = Defaults.AURORA_GRADIENT;
    // list of all biomes where aurora appears every 2 nights
    public List<String> biomes = new ArrayList<>();
}
