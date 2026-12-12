package net.distant.cosmos.core.client.render.universe.sky;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.soul.shade.impl.client.setting.ShadeGraphicsStorage;

public final class SkySettings {

    private static ClientLevel lastClientLevel;
    private static boolean customSky;
    private static boolean customAtmosphere;


    private SkySettings(){}

    public static boolean skybox(){
        return customSky && bound() && enabled("Custom Skybox");
    }

    public static boolean isCustomSkyboxEnabled() {
        return enabled("Custom Skybox");
    }

    public static boolean atmosphere() {
        return customAtmosphere && bound() && enabled("Custom Atmosphere");
    }

    public static void bind(boolean sky,boolean atmosphere) {
        lastClientLevel = Minecraft.getInstance().level;
        customSky = sky;
        customAtmosphere = atmosphere;
    }

    public static void invalidate(){
        lastClientLevel = null;
        customSky= false;
        customAtmosphere = false;
    }

    // custom sky only counts for the level it was bound on, new level = false until bind() again
    private static boolean bound(){
        return lastClientLevel != null && lastClientLevel == Minecraft.getInstance().level;
    }

    private static boolean enabled(String settingName) {
        Boolean toggle = (Boolean) ShadeGraphicsStorage.tab("Cosmic Horizons").tab("Sky").get(settingName);
        return toggle == null || toggle;
    }
}