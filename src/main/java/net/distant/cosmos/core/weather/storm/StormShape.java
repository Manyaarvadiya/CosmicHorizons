package net.distant.cosmos.core.weather.storm;

// the shape of a funnel from the ground to the top
public final class StormShape {

    // the profile of the funnel from ground to top. CONE_* widens it with height, TOP_* is the
    // flared top, MIN_* keeps it from turning into a needle while it is still touching down
    public static final float LEAN_BEND = 1.6f;
    public static final float MIN_RADIUS = 4f; // a funnel is never thinner than this

    private static final float CONE_TOP = 1.25f;
    private static final float CONE_POWER = 1.25f; // how the cone widens with height
    private static final float THICKNESS = 1.25f;
    private static final float TOP_GROW = 3f;
    private static final float GROW_POWER = 2f;
    private static final float MIN_REACH = 0.55f; // width kept while still coming down
    private static final float MIN_BODY = 0.8f;

    private StormShape() {}

    // t is 0 at the ground and 1 at the top
    public static float fraction(StormType type, float tickProgress, float reach, float body) {
        float cone = type.base() + (CONE_TOP - type.base()) * (float) Math.pow(tickProgress, CONE_POWER);
        float flare = THICKNESS * (1f + TOP_GROW * (float) Math.pow(tickProgress, GROW_POWER));
        float gather = MIN_REACH + (1f - MIN_REACH) * reach;
        float fullness = MIN_BODY + (1f - MIN_BODY) * body;
        return cone * flare * gather * fullness;
    }

    public static float radius(StormType type, float tickProgress, float reach, float body) {
        return Math.max(fraction(type, tickProgress, reach, body) * type.width(), MIN_RADIUS);
    }

    public static float ground(StormType type) {
        return radius(type, 0f, 1f, 1f);
    }

    public static float bend(float held, float height) {
        return (float) Math.pow(held, LEAN_BEND) * height;
    }
}
