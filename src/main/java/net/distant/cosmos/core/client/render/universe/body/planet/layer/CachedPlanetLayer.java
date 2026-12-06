package net.distant.cosmos.core.client.render.universe.body.planet.layer;

import net.distant.cosmos.api.universe.data.object.Planet;

import java.util.IdentityHashMap;
import java.util.Map;

// per planet state for a layer, keyed by identity because Planet has no equals
public abstract class CachedPlanetLayer<C> implements PlanetLayer {

    protected final Map<Planet, C> cache = new IdentityHashMap<>();

    @Override
    public void evict(Planet planet) {
        cache.remove(planet);
    }

    @Override
    public void clear() {
        cache.clear();
    }
}
