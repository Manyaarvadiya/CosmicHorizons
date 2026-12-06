package net.distant.cosmos.api.universe.data.sky;
import net.distant.cosmos.api.universe.data.Defaults;
import org.joml.Vector3f;

// higher documentation will be covered later when fix - making the editor
public class Orbit {

    public Vector3f rotation = new Vector3f(); // inital orbit rotation
    public Vector3f speed = new Vector3f(); // vector speed with which it will rotate with time, a unit vector means same as day cycle
    public float distance = Defaults.ORBIT_DISTANCE; // how far away the orbit is
}
