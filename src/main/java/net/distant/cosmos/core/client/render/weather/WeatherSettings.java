package net.distant.cosmos.core.client.render.weather;

import net.soul.shade.impl.client.setting.ShadeGraphicsStorage;

public final class WeatherSettings {

    private WeatherSettings(){}

    public static boolean aurora(){
        return !Boolean.FALSE.equals(tab().get("Aurora"));
    }

    // "High" / "Medium" / "Low", null when the option was never saved
    public static String auroraCount() {
        return (String) tab().get("Aurora Count");
    }

    public static boolean meteorTails() {
        return (Boolean) tab().get("Meteor Tails");
    }

    public static boolean cubicalTornado(){
        return "Cubical".equals(tab().get("Tornado Shape"));
    }

    private static ShadeGraphicsStorage.TabWrapper tab() {
        return ShadeGraphicsStorage.tab("Cosmic Horizons").tab("Weather");
    }
}
