package net.distant.cosmos.core.client.render.universe.body.planet.layer;

import net.distant.cosmos.api.universe.data.Model;
import net.distant.cosmos.api.universe.data.object.Planet;
import net.distant.cosmos.api.universe.render.RenderData;
import net.distant.cosmos.core.client.render.universe.body.light.BodyLight;
import net.distant.cosmos.core.client.render.universe.body.pass.RenderPass;

public interface PlanetLayer {
    boolean appliesTo(Planet planet);

    void render(RenderPass pass, Planet planet, Model placement, RenderData frameData, BodyLight hostLight);

    void evict(Planet planet);
    void clear();

    default void warm(Planet planet, RenderData frameData){}
}