package net.distant.cosmos.api.universe.data.object;

import net.distant.cosmos.api.universe.data.Defaults;
import org.joml.Vector2f;
import org.joml.Vector3f;

// higher documentation will be covered later when fix - making the editor
public class Ring {

    public String name = "ring";
    public Vector3f rotation = new Vector3f(); // rotation of the ring , set it to planets rotation to align
    public Vector2f scale = new Vector2f(Defaults.RING_SCALE); // vec2 as to allow to set inner and outer scale separately
    public String texture; // gradient texture of ring - needs to be horizontal

    // self explanatory
    public int particleCount = Defaults.RING_PARTICLE_COUNT;
    public float particleSize = Defaults.RING_PARTICLE_SIZE;
    public float particleHeight = Defaults.RING_PARTICLE_HEIGHT; // height of the ring volume
    public float particleLod = Defaults.RING_PARTICLE_LOD; // distance from which particles appear for this very specific ring
    public String particleTexture; // 6 side atlas of the particle, each side is considered for randomness
}
