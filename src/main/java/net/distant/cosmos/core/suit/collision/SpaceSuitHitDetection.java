package net.distant.cosmos.core.suit.collision;

import net.distant.cosmos.core.suit.SpaceSuitMovement;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import java.util.List;
import java.util.function.Predicate;

public final class SpaceSuitHitDetection {
    // player pos can be well away from the real box bcs of the offset, so the pre check is padded
    private static final double BODY_REACH = 3.0D;

    private SpaceSuitHitDetection() {}

    @Nullable
    public static EntityHitResult merge(Level currentLevel, @Nullable Entity shooter, Vec3 segmentStart, Vec3 segmentEnd,
                                        Predicate<Entity> filter,double margin, double maxDistSqr,
                                        @Nullable EntityHitResult vanilla) {
        List<? extends Player> players = currentLevel.players();

        if(players.isEmpty()) return vanilla;
        double minX=Math.min(segmentStart.x, segmentEnd.x) - margin - BODY_REACH;
        double minY = Math.min(segmentStart.y, segmentEnd.y) - margin - BODY_REACH;
        double minZ = Math.min(segmentStart.z, segmentEnd.z) - margin - BODY_REACH;
        double maxX = Math.max(segmentStart.x, segmentEnd.x) + margin + BODY_REACH;

        double maxY = Math.max(segmentStart.y,segmentEnd.y) + margin + BODY_REACH;
        double maxZ = Math.max(segmentStart.z, segmentEnd.z) + margin+BODY_REACH;
        double bestSqr = vanilla != null ? segmentStart.distanceToSqr(vanilla.getLocation()) : maxDistSqr;
        EntityHitResult mergedHit = vanilla;
        for(Player player : players) {
            if (player == shooter) continue;

            // cheap pre check befor the real clip
            if(player.getX() < minX || player.getX() > maxX
                    || player.getY() < minY || player.getY() > maxY
                    || player.getZ() < minZ || player.getZ() > maxZ) continue;
            // only players in the suit have the oriented box
            if (!SpaceSuitMovement.isActive(player) || !filter.test(player)) continue;

            double fraction = SpaceSuitCollision.createHitBox(player).clip(segmentStart, segmentEnd, margin);
            if(fraction < 0.0D) continue;
            Vec3 point = segmentStart.add(segmentEnd.subtract(segmentStart).scale(fraction));
            double distSqr = segmentStart.distanceToSqr(point);
            if (distSqr < bestSqr) {
                bestSqr = distSqr;
                mergedHit = new EntityHitResult(player, point);
            }
        }
        return mergedHit;
    }
}
