package net.distant.cosmos.core.ship.collision;

import net.distant.cosmos.core.entity.ship.Spaceship;
import net.distant.cosmos.core.suit.SpaceSuitMovement;
import net.distant.cosmos.core.suit.collision.OrientedBox;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.function.Predicate;

public final class SpaceshipHitDetection {

    // extra room around the ray when looking for ships, they are big
    private static final double SHIP_REACH = 6.0D;


    private SpaceshipHitDetection() {
    }

    @Nullable
    public static EntityHitResult merge(Level currentLevel, @Nullable Entity shooter, Vec3 segmentStart, Vec3 segmentEnd,
                                        Predicate<Entity> filter, double margin, double maxDistSqr,
                                        @Nullable EntityHitResult vanilla) {
        // only does anything in space, other dimensions keep the vanilla result
        if(!SpaceSuitMovement.isInSpace(currentLevel)){
            return vanilla;
        }
        AABB sweep = new AABB(segmentStart, segmentEnd).inflate(margin + SHIP_REACH);
        List<Spaceship> ships = currentLevel.getEntitiesOfClass(Spaceship.class, sweep);

        if(ships.isEmpty()) {
            return vanilla;
        }
        // throw the vanilla hit away if its a ship, we redo it with the real hull boxes
        EntityHitResult mergedHit = vanilla != null && !(vanilla.getEntity() instanceof Spaceship) ? vanilla : null;
        double bestSqr = mergedHit != null ? segmentStart.distanceToSqr(mergedHit.getLocation()) : maxDistSqr;

        for (Spaceship spaceship : ships) {
            // cant hit the ship youre sitting in
            if (shooter != null && shooter.getVehicle() == spaceship) {
                continue;
            }
            if(!filter.test(spaceship)) continue;

            double fraction = nearestHit(spaceship, segmentStart, segmentEnd, margin);
            if (fraction < 0.0D){
                continue;
            }

            Vec3 point = segmentStart.add(segmentEnd.subtract(segmentStart).scale(fraction));
            double distSqr = segmentStart.distanceToSqr(point);

            if (distSqr < bestSqr) {
                bestSqr = distSqr;
                mergedHit = new EntityHitResult(spaceship, point);
            }
        }

        return mergedHit;
    }

    private static double nearestHit(Spaceship spaceship,Vec3 segmentStart, Vec3 segmentEnd, double margin) {
        double nearest  = -1.0D;
        for(OrientedBox shipHullBox : SpaceshipCollision.createHitBoxes(spaceship)) {
            double fraction = shipHullBox.clip(segmentStart, segmentEnd, margin);

            if(fraction >= 0.0D && (nearest < 0.0D || fraction < nearest)) {
                nearest = fraction;
            }
        }

        return nearest;
    }
}
