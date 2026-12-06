package net.distant.cosmos.core.suit.collision;

import net.distant.cosmos.api.physics.obb.CosmosObbs;
import net.distant.cosmos.core.suit.SpaceSuitGeometry;
import net.distant.cosmos.core.capability.suit.SpaceSuitMovementProvider;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.BooleanOp;
import net.minecraft.world.phys.shapes.Shapes;
import org.joml.Quaternionf;
import org.joml.Vector3f;

// collision entry points for a suited player. The vanilla bounding box is shrunk to a tiny cube while the suit is active,
// so movement is resolved against an OrientedBox that follows the rotation of the body.
public class SpaceSuitCollision {

    private static final double REACH_MARGIN=0.01D;
    // size of the little box used to see if the eye is inside a block
    private static final double EYE_SPAN = 0.2D;

    public static Vec3 collide(Player player, Vec3 motion) {
        if (motion.lengthSqr() == 0.0D) {
            return motion;
        }

        OrientedBox shipHullBox = createBox(player, isSwimming(player));
        // swept area, motion length plus a margin around the rotated bounds
        AABB region = shipHullBox.bounds().inflate(motion.length() + REACH_MARGIN);

        return shipHullBox.slide(CollisionObstacles.gather(player, region), CosmosObbs.near(player, region), motion);
    }

    public static Vec3 depenetrate(Player player) {
        return depenetrate(player, isSwimming(player));
    }

    public static Vec3 depenetrate(Player player, boolean swimming){
        OrientedBox shipHullBox = createBox(player, swimming);
        AABB area = shipHullBox.bounds().inflate(REACH_MARGIN);
        return shipHullBox.pushOut(CollisionObstacles.gather(player, area), CosmosObbs.near(player, area));
    }

    public static boolean isBlocked(Player player, boolean swimming) {
        OrientedBox shipHullBox = createBox(player, swimming);

        AABB area = shipHullBox.bounds().inflate(REACH_MARGIN);
        for (AABB obstacle : CollisionObstacles.gather(player, area)){
            if (shipHullBox.overlaps(obstacle)) return true;
        }
        for(OrientedBox otherHullBox : CosmosObbs.near(player, area)) {
            if (shipHullBox.overlaps(otherHullBox)) return true;
        }

        return false;
    }

    public static boolean isEyeBuried(Player player){
        Level currentLevel = player.level();
        // by hand bcs the vanilla check is off with the shrunk aabb
        AABB eyeBox  = AABB.ofSize(player.getEyePosition(), EYE_SPAN, EYE_SPAN, EYE_SPAN);

        return BlockPos.betweenClosedStream(eyeBox).anyMatch(blockPosition -> {
            BlockState blockState = currentLevel.getBlockState(blockPosition);
            return !blockState.isAir()
                    && blockState.isSuffocating(currentLevel, blockPosition)
                    && Shapes.joinIsNotEmpty(
                    blockState.getCollisionShape(currentLevel, blockPosition).move(blockPosition.getX(), blockPosition.getY(), blockPosition.getZ()),
                    Shapes.create(eyeBox),
                    BooleanOp.AND
            );
        });
    }

    public static OrientedBox createHitBox(Player player){
        return createBox(player, isSwimming(player));
    }

    private static boolean isSwimming(Player player) {
        return player.getCapability(SpaceSuitMovementProvider.CAPABILITY)
                .map(suitMovement -> suitMovement.isSwimming())
                .orElse(false);
    }

    private static OrientedBox createBox(Player player, boolean swimming) {
        Quaternionf boxFrame = SpaceSuitGeometry.getBoxFrame(player, 1.0F);
        Vec3 center=player.position().add(SpaceSuitGeometry.getBoxCenter(player, swimming));
        double halfWidth = SpaceSuitGeometry.getBoxHalfWidth(swimming);
        double halfHeight = SpaceSuitGeometry.getBoxHalfHeight(swimming);

        double[][] axes = {
                axis(boxFrame, 1.0F, 0.0F, 0.0F),
                axis(boxFrame, 0.0F, 1.0F, 0.0F),
                axis(boxFrame, 0.0F, 0.0F, 1.0F)
        };
        return new OrientedBox(center.x, center.y, center.z, axes, halfWidth, halfHeight, halfWidth);
    }

    // same helper is in SpaceshipCollision
    private static double[] axis(Quaternionf rotation, float xValue, float yValue, float zValue) {
        Vector3f rotated = new Vector3f(xValue, yValue, zValue).rotate(rotation);
        return new double[]{rotated.x, rotated.y, rotated.z};
    }
}
