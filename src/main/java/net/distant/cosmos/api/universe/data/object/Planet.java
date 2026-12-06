package net.distant.cosmos.api.universe.data.object;
import net.distant.cosmos.api.universe.data.Body;
import net.distant.cosmos.api.universe.render.RenderData;
import net.distant.cosmos.core.client.render.universe.body.BodyRenderers;

import java.util.ArrayList;
import java.util.List;


// higher documentation will be covered later when fix - making the editor
public class Planet extends Body {

    // normal planets can have stuff like normal maps and base stuff
    // gas allows you to have flow texture, otherwise its just normal
    public enum Type { NORMAL, GAS }

    public Type planetType = Type.NORMAL;

    public TextureSlots textures= new TextureSlots();
    public Atmosphere atmosphere;
    public Clouds clouds;
    public final List<Ring> rings = new ArrayList<>();

    public Planet() {
        super(Kind.PLANET);
    }

    public Planet addRing(Ring ring){
        rings.add(ring);
        return this;
    }
    public boolean hasAtmosphere(){
        return atmosphere != null;
    }

    public boolean hasClouds() {
        return clouds != null;
    }

    public boolean hasRings() {
        return !rings.isEmpty();
    }

    @Override
    public void render(RenderData renderData) {
        BodyRenderers.PLANET.render(this, renderData);
    }
}