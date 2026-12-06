package net.distant.cosmos.core.client.render.universe.sky.flare;

import net.distant.cosmos.api.universe.data.object.Star;
import org.joml.Matrix4f;
import org.joml.Vector3f;
public final class FlareBatch {

    private final LensFlareRenderer lensFlare;

    private boolean active;
    public FlareBatch(LensFlareRenderer lensFlare){
        this.lensFlare= lensFlare;
    }

    public void reset() {
        active =false;
    }


    public boolean isActive() {
        return active;
    }

    public void add(Star star) {
        begin();
        lensFlare.addSource(star);
    }

    public void add(Star star, Vector3f position, float radius) {
        begin();
        lensFlare.addSource(star, position, radius);
    }

    public void end(Matrix4f projMat,Matrix4f viewMat) {
        if (active) lensFlare.endFrame(projMat,viewMat);
    }

    public void render(){
        if (active) lensFlare.render();
    }

    // first add starts the flare frame, stays inactive when nothing was added
    private void begin() {
        if (active) return;
        lensFlare.beginFrame();
        active = true;
    }
}