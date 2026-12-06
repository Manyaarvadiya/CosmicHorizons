package net.distant.cosmos.api.universe.data.weather;

import net.distant.cosmos.api.universe.data.Defaults;
import org.joml.Vector3f;

// higher documentation will be covered later when fix - making the editor
public class Storm {

    public float twister = 0f; // 0 to 1 * 100 chance of it happening per timer
    public float tornado = 0f; // 0 to 1 * 100 chance of it happening per timer
    public float thunder = 0f; // 0 to 1 * 100 chance of it happening per timer
    // just choose the average dimension color, overowld its white but will appear dark
    public Vector3f color = new Vector3f(Defaults.STORM_COLOR);
    // ticks after which to roll the dice for the events
    public int timer = Defaults.STORM_TIMER;
}
