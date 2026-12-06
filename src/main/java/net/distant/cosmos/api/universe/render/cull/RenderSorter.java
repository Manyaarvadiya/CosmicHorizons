package net.distant.cosmos.api.universe.render.cull;

import net.distant.cosmos.api.universe.data.Body;
import net.distant.cosmos.api.universe.data.StarScape;
import net.distant.cosmos.api.universe.render.Renderable;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
public class RenderSorter {

    private final List<Renderable> sorted = new ArrayList<>();
    private final Vector3f camera = new Vector3f();
    private final Comparator<Renderable> farToNear = (first, second) -> Float.compare(distanceSq(second), distanceSq(first));

    private boolean dirty = true; // set when bodies get added or removed

    public void invalidate(){
        dirty = true;
    }

    // far to near so the closser ones get drawn on top
    public List<Renderable> getFarToNear(StarScape starScape, Vector3f camPos) {
        if(dirty) {
            sorted.clear();
            for(Body body : starScape.all()) sorted.add(body);
            dirty =false;
        }

        camera.set(camPos);
        sorted.sort(farToNear);
        return sorted;
    }

    private float distanceSq(Renderable renderable) {
        return renderable.model().position.distanceSquared(camera);
    }
}
