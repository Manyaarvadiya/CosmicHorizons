package net.distant.cosmos.core.client.render.universe.body;

import net.distant.cosmos.api.universe.data.Body;
import net.distant.cosmos.core.client.render.universe.body.blackhole.BlackHoleRenderer;
import net.distant.cosmos.core.client.render.universe.body.planet.PlanetRenderer;
import net.distant.cosmos.core.client.render.universe.body.star.StarRenderer;

import java.util.List;

public final class BodyRenderers {

    public static final PlanetRenderer PLANET = new PlanetRenderer();
    public static final StarRenderer STAR=new StarRenderer();
    public static final BlackHoleRenderer BLACK_HOLE=new BlackHoleRenderer();
    private static final List<BodyRenderer<?>> ALL= List.of(PLANET, STAR, BLACK_HOLE);

    private BodyRenderers() {}
    // null when nothing handles that body
    @SuppressWarnings("unchecked")
    public static BodyRenderer<Body> of(Body body){
        for (BodyRenderer<?> renderer : ALL) {
            if(renderer.bodyType().isInstance(body)) return (BodyRenderer<Body>) renderer;
        }
        return null;
    }

    // just in case
    public static void clearCaches(){
        PLANET.clearCache();
    }
}