package net.distant.cosmos.api.physics.obb;

import net.distant.cosmos.core.ship.hull.HullBox;
import net.distant.cosmos.core.suit.collision.OrientedBox;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;

// turns hull boxes (model space, relative to some origin) into world space OrientedBoxes. this is the part every ObbSource needs,
// a moving platform or a door can build its boxes() with this and register itself in CosmosObbs, no ship needed
public final class ObbShapes {

    private ObbShapes() {
    }

    public static OrientedBox boxOf(Vec3 origin, Quaternionf rotation, HullBox hullBox) {
        Vector3f offset = new Vector3f(hullBox.center()).rotate(rotation);
        Vector3f half = hullBox.half();

        double[][] axes = {
                axisOf(rotation, 1.0F, 0.0F, 0.0F),
                axisOf(rotation, 0.0F, 1.0F, 0.0F),
                axisOf(rotation, 0.0F, 0.0F, 1.0F)
        };

        return new OrientedBox(origin.x + offset.x, origin.y + offset.y, origin.z + offset.z, axes, half.x, half.y, half.z);
    }

    public static List<OrientedBox> boxesOf(Vec3 origin, Quaternionf rotation, List<HullBox> hullBoxes) {
        Quaternionf frame = new Quaternionf(rotation).normalize();
        List<OrientedBox> boxes = new ArrayList<>(hullBoxes.size());
        for (HullBox hullBox : hullBoxes) {
            boxes.add(boxOf(origin, frame, hullBox));
        }
        return boxes;
    }

    private static double[] axisOf(Quaternionf rotation, float axisX, float axisY, float axisZ) {
        Vector3f rotated = new Vector3f(axisX, axisY, axisZ).rotate(rotation);
        return new double[]{rotated.x, rotated.y, rotated.z};
    }
}
