package net.distant.cosmos.core.util;

public final class CosmosDebug {

    private CosmosDebug() {}

    private static boolean enabled = false;
    public static boolean isEnabled() {
        return enabled;
    }

    public static boolean toggle() {
        enabled = !enabled;
        return enabled;
    }
    public static void set(boolean debugOn){
        enabled = debugOn;
    }
}