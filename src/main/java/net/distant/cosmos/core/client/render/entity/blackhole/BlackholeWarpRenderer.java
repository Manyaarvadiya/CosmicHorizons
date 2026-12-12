package net.distant.cosmos.core.client.render.entity.blackhole;

import net.distant.cosmos.api.universe.data.object.BlackHole;
import net.distant.cosmos.api.universe.render.RenderData;
import net.distant.cosmos.core.client.render.universe.body.BodyRenderers;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;

public final class BlackholeWarpRenderer {

    private static final float MODEL_SCALE_DIVISOR = 1.25f; // turns the grenade size into the body model scale
    private static final String NAMESPACE = "cosmos";

    // static list, only touched from the render thread
    private static final List<Pending> pending=new ArrayList<>(); // holes waiting for the flush

    private record Pending(Vector3f position, Vector3f rotation, float size) {}

    private BlackholeWarpRenderer() {}

    // only queues the hole, flush() draws it later. the warp needs the universe RenderData which isnt around during the entity pass
    static void render(Vector3f warpPosition,Vector3f rot, float size) {
        if (size <= 0f) return;

        pending.add(new Pending(new Vector3f(warpPosition), new Vector3f(rot), size));
    }

    public static void clear(){
        pending.clear();
    }

    public static boolean hasPending() {
        return !pending.isEmpty();
    }
    // draws them all with the universe blackhole renderer
    public static void flush(RenderData renderData) {
        if (pending.isEmpty()) return;

        RenderData warpData  = renderData.copy();
        warpData.namespace = NAMESPACE;

        for (Pending pend : pending) {
            // warp() = the lensing only version, no accretion disk
            BlackHole warpHole = new BlackHole().warp();
            warpHole.model.position = pend.position();
            warpHole.model.rotation = pend.rotation();
            warpHole.model.scale = pend.size() / MODEL_SCALE_DIVISOR;

            BodyRenderers.BLACK_HOLE.render(warpHole, warpData);
        }

        pending.clear();
    }
}
