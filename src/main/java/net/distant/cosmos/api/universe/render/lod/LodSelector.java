package net.distant.cosmos.api.universe.render.lod;

import net.distant.cosmos.api.universe.data.Model;
import org.joml.Vector3d;

public final class LodSelector {

    // minimum coverage (size over distance) for each tier, under LOW it is minimal
    private static final float FULL=0.25f;
    private static final float HIGH = 0.08f;
    private static final float MEDIUM = 0.02f;
    private static final float LOW = 0.005f;

    private LodSelector() {}

    public static int level(Model model, Vector3d camera, float projScl) {

        double dx = model.position.x() - camera.x();
        double dy = model.position.y() - camera.y();
        double dz = model.position.z() - camera.z();

        // floor so it never divides by zero
        double distance = Math.max(Math.sqrt(dx * dx + dy * dy + dz*dz), 1.0E-4);

        double coverage = model.scale * projScl / distance;

        if (coverage >= FULL) return DetailTier.FULL.level();
        if(coverage >= HIGH) return DetailTier.HIGH.level();
        if(coverage >= MEDIUM) return DetailTier.MEDIUM.level();
        if(coverage >= LOW) return DetailTier.LOW.level();

        return DetailTier.MINIMAL.level();
    }
}
