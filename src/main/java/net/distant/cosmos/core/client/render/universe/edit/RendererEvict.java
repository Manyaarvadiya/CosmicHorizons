package net.distant.cosmos.core.client.render.universe.edit;

import net.distant.cosmos.api.universe.data.Body;
import net.distant.cosmos.api.universe.data.StarScape;
import net.distant.cosmos.api.universe.data.object.Planet;
import net.distant.cosmos.api.universe.event.UniverseChange;
import net.distant.cosmos.api.universe.event.UniverseListener;
import net.distant.cosmos.api.universe.render.CosmosRenderer;
import net.distant.cosmos.api.universe.render.RenderData;
import net.distant.cosmos.core.client.render.universe.UniverseRenderers;
import net.distant.cosmos.core.client.render.universe.body.BodyRenderers;

import java.util.Queue;
import java.util.concurrent.ConcurrentLinkedQueue;

public class RendererEvict implements UniverseListener, CosmosRenderer {

    private final Queue<UniverseChange> pending = new ConcurrentLinkedQueue<>();

    @Override
    public void changed(UniverseChange change) {
        pending.add(change);
    }

    @Override
    public void renderTickStart(RenderData renderData){
        UniverseChange change;
        while ((change = pending.poll()) != null) {
            if (change instanceof UniverseChange.ReplacedAll all) {
                for (StarScape scape : all.before().values()) evict(scape);
            } else if(change instanceof UniverseChange.ScapeRemoved removed) {
                evict(removed.scape());
            } else if (change instanceof UniverseChange.ScapeReplaced replaced){
                evict(replaced.before());
            } else if(change instanceof UniverseChange.BodyRemoved removed){
                for(Body body : removed.removed()) evict(body);
            } else if(change instanceof UniverseChange.BodyChanged changedBody) {
                evict(changedBody.before());
            }
        }
    }

    private void evict(StarScape scape) {
        for (Planet planet : scape.planets()) BodyRenderers.PLANET.evict(planet);
        UniverseRenderers.SKYBOX.evict(scape.skybox);
    }

    private void evict(Body body) {
        if (body instanceof Planet planet) BodyRenderers.PLANET.evict(planet);
    }
}
