package net.distant.cosmos.core.client.render.universe.body;

import net.distant.cosmos.api.universe.data.Body;
import net.distant.cosmos.api.universe.data.Model;
import net.distant.cosmos.api.universe.render.RenderData;
import net.distant.cosmos.core.client.render.universe.body.light.BodyLight;
import net.soul.shade.api.shard.Color;

public interface BodyRenderer<T extends Body> {

    Class<T> bodyType();

    void render(T body, RenderData bodyFrameData, BodyLight hostLight, Color debugColor);

    void renderSky(T body, Model placement, RenderData bodyFrameData, BodyLight hostLight);

    void warm(T body,RenderData bodyFrameData);

    // lit ones get a real sun direction in the sky, the rest use BodyLight.DEFAULT
    default boolean isLit(){
        return false;
    }

    default float skyScaleFactor() {
        return 2f;
    }
    default void render(T body, RenderData bodyFrameData) {
        render(body, bodyFrameData, BodyLight.DEFAULT, null);
    }


    default void render(T body, RenderData bodyFrameData, BodyLight hostLight) {
        render(body, bodyFrameData, hostLight, null);
    }
}