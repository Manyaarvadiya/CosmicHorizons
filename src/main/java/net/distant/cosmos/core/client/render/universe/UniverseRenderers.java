package net.distant.cosmos.core.client.render.universe;

import net.distant.cosmos.core.client.render.universe.sky.flare.LensFlareRenderer;
import net.distant.cosmos.core.client.render.universe.skybox.SkyboxRenderer;
public final class UniverseRenderers {

    public static final SkyboxRenderer SKYBOX = new SkyboxRenderer();
    public static final LensFlareRenderer LENS_FLARE =new LensFlareRenderer();
    private UniverseRenderers() {}
}