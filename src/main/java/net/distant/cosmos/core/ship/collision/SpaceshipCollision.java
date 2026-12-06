package net.distant.cosmos.core.ship.collision;

import net.distant.cosmos.api.physics.obb.CosmosObbs;
import net.distant.cosmos.api.physics.obb.ObbShapes;
import net.distant.cosmos.core.entity.ship.Spaceship;
import net.distant.cosmos.core.ship.hull.HullBox;
import net.distant.cosmos.core.suit.collision.CollisionObstacles;
import net.distant.cosmos.core.suit.collision.OrientedBox;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;

import java.util.List;

// collision for the oriented hull boxes of a spaceship against blocks and other oriented boxes. collide slides the ship along its motion,
// depenetrate pushes it out of overlaps and isBlocked tests a rotation without moving anything.
public final class SpaceshipCollision {

    private static final double REACH_MARGIN = 0.01D;
    private static final double PUSH_REACH = 1.0D;
    private static final double MAX_PUSH = 0.75D;
    // slide a few times over all the boxes bcs moving one can block another, 3 was enough so far
    private static final int SETTLE_PASSES = 3;

    private SpaceshipCollision(){
    }

    public static Vec3 collide(Spaceship spaceship, Vec3 motion) {
        if(motion.lengthSqr() == 0.0D) {
            return motion;
        }

        List<OrientedBox> boxes = createBoxes(spaceship, spaceship.getRotations());
        AABB region = reach(boxes).inflate(motion.length() + REACH_MARGIN);
        List<AABB> obstacles = CollisionObstacles.gather(spaceship, region);
        List<OrientedBox> others = CosmosObbs.near(spaceship, region);

        Vec3 allowedMotion = motion;

        for(int collisionPass = 0; collisionPass < SETTLE_PASSES; collisionPass++) {
            Vec3 before = allowedMotion;

            for (OrientedBox shipHullBox : boxes){
                allowedMotion  = shipHullBox.slide(obstacles, others, allowedMotion);
            }

            if(allowedMotion.equals(before)) {
                break;
            }
        }

        return allowedMotion;
    }

    // accumulates a push per hull box over a few passes until nothing overlaps anymore. The total is clamped to MAX_PUSH
    public static Vec3 depenetrate(Spaceship spaceship) {
        Quaternionf frame = new Quaternionf(spaceship.getRotations()).normalize();
        AABB region = reach(createBoxes(spaceship, frame)).inflate(PUSH_REACH);
        List<AABB> obstacles = CollisionObstacles.gather(spaceship, region);
        List<OrientedBox> others = CosmosObbs.near(spaceship, region);


        Vec3 total = Vec3.ZERO;

        for(int collisionPass = 0; collisionPass < SETTLE_PASSES; collisionPass++){
            boolean moved = false;

            for(HullBox hull : spaceship.getHullBoxes()) {
                Vec3 push = createBox(spaceship, hull, frame, total).pushOut(obstacles, others);

                if (push.lengthSqr() > 0.0D) {
                    total = total.add(push);
                    moved = true;
                }
            }

            if(!moved) {
                break;
            }
        }

        // cap the push so a bad overlap cant launch the ship
        if (total.length() > MAX_PUSH){
            return total.scale(MAX_PUSH / total.length());
        }

        return total;
    }
    // true when the hull, oriented with the given rotation at its current posistion, overlaps any block or other oriented box
    public static boolean isBlocked(Spaceship spaceship, Quaternionf rotation){
        List<OrientedBox> boxes = createBoxes(spaceship, rotation);
        AABB area = reach(boxes).inflate(REACH_MARGIN);
        List<AABB> obstacles = CollisionObstacles.gather(spaceship, area);
        List<OrientedBox> others = CosmosObbs.near(spaceship, area);

        for (OrientedBox shipHullBox : boxes) {
            for (AABB obstacle : obstacles) {
                if (shipHullBox.overlaps(obstacle)) {
                    return true;
                }
            }
            for (OrientedBox otherHullBox : others) {
                if (shipHullBox.overlaps(otherHullBox)) return true;
            }
        }
        return false;
    }

    public static List<OrientedBox> createHitBoxes(Spaceship spaceship){
        return createBoxes(spaceship, spaceship.getRotations());
    }

    private static List<OrientedBox> createBoxes(Spaceship spaceship, Quaternionf rotation) {
        return ObbShapes.boxesOf(spaceship.position(), rotation, spaceship.getHullBoxes());
    }

    // hull center is in ship space so it gets rotated inside ObbShapes, shift is only used by depenetrate
    private static OrientedBox createBox(Spaceship spaceship, HullBox hull, Quaternionf frame, Vec3 shift){
        return ObbShapes.boxOf(spaceship.position().add(shift), frame, hull);
    }

    // union of all the box bounds
    // boxes.get(0) blows up if a ship has no hull boxes
    private static AABB reach(List<OrientedBox> boxes){
        AABB union = boxes.get(0).bounds();

        for (int i = 1; i < boxes.size(); i++) {
            union = union.minmax(boxes.get(i).bounds());
        }

        return union;
    }
}
