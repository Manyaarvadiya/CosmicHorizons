package net.distant.cosmos.api.universe.render.cull;

import net.distant.cosmos.api.universe.data.Body;
import net.distant.cosmos.api.universe.data.object.BlackHole;
import net.distant.cosmos.api.universe.render.Renderable;
import org.joml.Vector3d;
import org.joml.Vector3f;

import java.util.List;


// hides bodies that are fully behind a closer one, worked out from the angles seen by the camera
public class OcclusionCuller {
    private static final float SOLID_RATIO = 0.35f; // share of the model scale that actualy blocks the view

    private boolean[] occluded = new boolean[0];

    public void update(List<Renderable> farToNear, Vector3d cam) {
        int size = farToNear.size();
        if(occluded.length < size) occluded= new boolean[size];
        for (int i= 0; i < size; i++) occluded[i] = isHidden(farToNear, i, cam);
    }

    public boolean isOccluded(int renderableIndex){
        return renderableIndex >= 0 && renderableIndex < occluded.length && occluded[renderableIndex];
    }

    private boolean isHidden(List<Renderable> renderables, int renderableIndex, Vector3d cam){
        if(!(renderables.get(renderableIndex) instanceof Body body)) return false;
        Vector3f position = body.model.position;
        double dx = position.x() - cam.x();
        double dy = position.y() - cam.y();
        double dz = position.z() - cam.z();
        double dist = Math.sqrt(dx * dx + dy * dy + dz * dz);
        double bodyReach = CullBounds.bodyRadius(body, body.model);
        if(dist <= bodyReach) return false;

        double bodyAngular = Math.asin(Math.min(1.0, bodyReach / dist));

        for(int j= renderableIndex+1; j < renderables.size(); j++){

            // black holes dont block anything, otherwise they cant bend space yk
            if (!(renderables.get(j) instanceof Body other) || other instanceof BlackHole) continue;
            Vector3f otherPos = other.model.position;

            double otherDx = otherPos.x() - cam.x();
            double otherDy = otherPos.y() - cam.y();
            double otherDz = otherPos.z() - cam.z();

            double otherDist = Math.sqrt(otherDx * otherDx+otherDy * otherDy + otherDz * otherDz);
            double solid = other.model.scale * SOLID_RATIO;

            if(otherDist <= solid || otherDist >= dist) continue;

            double otherAngular = Math.asin(Math.min(1.0, solid / otherDist));

            double cosAngle = (dx * otherDx + dy*otherDy + dz * otherDz) / (dist * otherDist);
            double separation = Math.acos(Math.max(-1.0, Math.min(1.0, cosAngle)));
            // body sits fully inside the other ones angular size

            if(separation + bodyAngular <= otherAngular) return true;
        }
        return false;
    }
}
