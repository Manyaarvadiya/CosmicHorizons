package net.distant.cosmos.core.client.render.suit;
public class SpaceSuitMenuState {
    // flag for "the suit is being drawn inside a menu", the events check it so they skip
    private static boolean rendering;
    public static boolean isRendering() { return rendering; }
    public static void setRendering(boolean rendering) {
        SpaceSuitMenuState.rendering = rendering;
    }
}
