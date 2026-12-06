package net.distant.cosmos.api.universe.light;

import net.distant.cosmos.api.universe.light.shading.ShadowFilter;

public final class LightSettings {

    // all of these are tweakable live
    public static float sunLitMinShade = 0.75F;
    public static float unlitMinShade = 0.85F;
    public static float faceContrast = 0.5F;
    public static float terminatorWidth = 0.12F;
    public static float ambientLightOverride = 0.03F;
    public static int entitySkyLight = 15;
    public static float entitySmoothingSeconds = 0.15F;
    public static float partialOpacityScale = 1.0F;
    public static float rebuildAngleDegrees = 10.0F;
    public static long minRebuildIntervalMs = 6000L;
    public static long updateBudgetMs = 2L;
    public static ShadowFilter shadowFilter = ShadowFilter.TENT;

    private LightSettings(){}
}
