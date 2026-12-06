package net.distant.cosmos.core.client.render.universe.lod;

import net.distant.cosmos.api.universe.data.Body;
import net.distant.cosmos.api.universe.data.object.Planet;
import net.distant.cosmos.api.universe.render.RenderData;
import net.distant.cosmos.api.universe.render.Renderable;
import net.distant.cosmos.api.universe.render.lod.DetailTier;
import net.distant.cosmos.core.client.render.universe.body.BodyRenderer;
import net.distant.cosmos.core.client.render.universe.body.BodyRenderers;

import java.util.List;

public class LodWarmer {

    private static final int TIERS = DetailTier.values().length;

    private final boolean particles;
    private int cursor;
    private int knownSize = -1;
    private boolean complete;

    public LodWarmer() {
        this(true);
    }

    public LodWarmer(boolean particles){
        this.particles = particles;
    }
    public void reset(){
        cursor = 0;
        knownSize = -1;
        complete = false;
    }

    public boolean isComplete(){
        return complete;
    }

    public void update(List<? extends Renderable> renderables,RenderData renderData) {
        int bodyCount = renderables.size();
        if (bodyCount != knownSize){
            knownSize = bodyCount;
            cursor = 0;
            complete = false;
        }
        if (complete) return;
        if (cursor >= bodyCount * TIERS){
            complete = true;
            return;
        }
        // warms one body at one tier per call
        int bodyIndex = cursor / TIERS;
        int tierLevel = cursor % TIERS + 1;
        cursor++;

        if(!(renderables.get(bodyIndex) instanceof Body body)) return;
        BodyRenderer<Body> renderer = BodyRenderers.of(body);
        if(renderer == null) return;

        renderData.lod = tierLevel;
        renderer.warm(body, renderData);
        if(tierLevel == 1 && body instanceof Planet planet) BodyRenderers.PLANET.warmRings(planet, renderData, particles);
    }
}
