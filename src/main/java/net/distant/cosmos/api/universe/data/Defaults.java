package net.distant.cosmos.api.universe.data;

import org.joml.Vector2f;
import org.joml.Vector3f;
import org.joml.Vector4f;

// higher documentation will be covered later when fix - making the editor
// these values can be referenced to get a middle ground when making stuff
// they will be mentioned in the editor as well later
public final class Defaults {

    private Defaults() {}

    // star
    public static float STAR_TEMPERATURE_K = 5800f;
    public static float STAR_LUMINOSITY = 1.4f;
    public static Vector3f STAR_SUN_COLOR = new Vector3f(1f, 0.8f, 0.2f);
    public static Vector3f STAR_INNER_COLOR = new Vector3f(1f, 1f, 0.9f);
    public static Vector3f STAR_BLOOM_COLOR = new Vector3f(1f, 0.5f, 0f);

    // black hole
    public static float BLACKHOLE_TEMPERATURE_K = 0f;
    public static float BLACKHOLE_ACCRETION_SPEED = 0.095f;
    public static float BLACKHOLE_ACCRETION_SCALE =1.3f;
    public static float BLACKHOLE_ACCRETION_TWIST = 3.5f;
    public static float BLACKHOLE_BLOOM_STRENGTH = 0.35f;
    public static Vector3f BLACKHOLE_INNER_COLOR = new Vector3f(1f, 1f, 1f);
    public static Vector3f BLACKHOLE_MIDDLE_COLOR = new Vector3f(1f, 0.6f, 0.2f);
    public static Vector3f BLACKHOLE_OUTER_COLOR = new Vector3f(0.8f, 0.3f, 0.05f);
    public static Vector3f BLACKHOLE_BLOOM_COLOR = new Vector3f(1f, 0.5f, 0f);

    // planet atmosphere
    public static float ATMOSPHERE_FALLOFF = 3.5f;
    public static float ATMOSPHERE_SCATTER = 20f;
    public static float ATMOSPHERE_THICKNESS = 1f;
    public static Vector3f ATMOSPHERE_WAVELENGTH = new Vector3f(700f, 530f, 440f);

    // clouds
    public static float CLOUDS_DENSITY = 0.5f;
    public static float CLOUDS_SIZE = 1f;
    public static float CLOUDS_SPEED = 0f;
    public static float CLOUDS_WIND = 0f;
    public static float CLOUDS_MORPH = 0f;
    public static Vector4f CLOUDS_COLOR = new Vector4f(1f, 1f, 1f, 1f);

    // aurora
    public static Vector3f AURORA_TOP = new Vector3f(0f, 0f, 0f);
    public static Vector3f AURORA_UPPER = new Vector3f(0f, 0.15f, 0.3f);
    public static Vector3f AURORA_MID = new Vector3f(0f, 0.55f, 0.35f);
    public static Vector3f AURORA_BOTTOM=new Vector3f(0.1f, 0.9f, 0.45f);
    public static float AURORA_GRADIENT = 0.04f;
    // storm
    public static Vector3f STORM_COLOR = new Vector3f(1f, 1f, 1f);
    public static int STORM_TIMER = 1000;

    // meteor
    public static float METEOR_SHOWER = 0f;
    public static float METEOR_CRASH = 0f;
    public static int METEOR_TIMER=1000;
    public static int METEOR_BUNCHES = 3;
    public static int METEOR_BUNCH_SIZE = 4;
    public static int METEOR_RANDOMS = 5;
    public static boolean METEOR_ATMOSPHERE = false;
    // ring
    public static Vector2f RING_SCALE = new Vector2f(1f, 2f);
    public static int RING_PARTICLE_COUNT = 2000;
    public static float RING_PARTICLE_SIZE = 180f;
    public static float RING_PARTICLE_HEIGHT = 30f;
    public static float RING_PARTICLE_LOD = 512f;

    // sky atmosphere (child skybox atmosphere seen from a body's own sky) - doesnt depend on the model atmosphere
    public static Vector3f SKY_ATMOSPHERE_DAY = new Vector3f(0.090f, 0.420f, 0.960f);
    public static Vector3f SKY_ATMOSPHERE_NIGHT = new Vector3f(0f, 0f, 0f);
    public static Vector3f SKY_ATMOSPHERE_GLOW = new Vector3f(1.400f, 0.320f, 0.030f);
    public static Vector3f SKY_ATMOSPHERE_HAZE= new Vector3f(0.980f, 0.480f, 0.120f);
    public static float SKY_ATMOSPHERE_DENSITY = 1f;

    // starscape skybox
    public static float SKYBOX_DISTANCE = 0.42f;
    public static Vector3f SKYBOX_QUASAR_COLOR = new Vector3f(0.557f, 0.5f, 0.6f);
    public static Vector3f LIGHT_COLOR = new Vector3f(1f, 1f, 1f);

    // dimension
    public static float DIMENSION_GRAVITY = 1f;
    public static float DIMENSION_ESCAPE_RADIUS = 0f;

    // model / body
    public static float MODEL_SCALE = 1f;
    public static String MODEL_SHARD = "cosmos:shape/cube";

    // texture emission
    public static float EMISSION_STRENGTH = 1f;

    // orbit
    public static float ORBIT_DISTANCE = 1f;
    public static float SKY_BODY_SCALE = 1f;
    public static int SKY_BODY_PHASES = 0;
}