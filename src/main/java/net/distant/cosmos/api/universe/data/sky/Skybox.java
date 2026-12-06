package net.distant.cosmos.api.universe.data.sky;

import net.distant.cosmos.api.universe.data.Defaults;
import org.joml.Vector3f;

// higher documentation will be covered later when fix - making the editor
public class Skybox {

    // gen uses seed to generate everything
    // pre allows you to use custom colors
    // texture allows you to use a predefined the tbw-ens cube texture
    public enum Type { GEN, PRE, TEXTURE }
    // classic is well classic - bake time 33 ms
    // twisted gives the galaxy multiple arms - bake time 50 ms
    // quasar renders in a jet in the middle of the galaxy - bake time 60 ms
    public enum Shape { CLASSIC, TWISTED, QUASAR }
    public Type type = Type.GEN;
    public Shape shape = Shape.CLASSIC;
    public long seed = 0L;

    // PRE
    public Vector3f coreColor; // the color at the core
    public Vector3f middleColor; // the color in between the core and edges
    public Vector3f edgeColor; // color of the arms
    public Vector3f quasarColor; // color of quasar in case the shape is quasar
    public float distance=Defaults.SKYBOX_DISTANCE; // how far away to render the galaxy

    // TEXTURE
    public String texturePath;
    public Vector3f textureRotation;

    public boolean isQuasar() {
        return shape == Shape.QUASAR;
    }
}
