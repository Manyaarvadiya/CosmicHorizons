package net.distant.cosmos.api.universe.render;

import net.distant.cosmos.api.universe.data.Model;

public interface Renderable {

    Model model();
    String dimensionId();

    void render(RenderData renderData);
}