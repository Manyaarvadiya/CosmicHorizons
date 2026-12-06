package net.distant.cosmos.core.physics;

import net.minecraft.core.Direction;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

import java.util.ArrayList;
import java.util.List;

public final class ContactProbe {

    // how far (in blocks) we look past the hitbox for a block, 0.03 is enough to catch resting contact
    private static final double REACH = 0.03;
    private static final double EPSILON = 1e-7;
    private static final Direction[] DIRECTIONS = Direction.values();

    private ContactProbe() {}

    // bit per Direction ordinal, set when a block is against that side. the charge uses it to pick which face to stick to
    public static int touching(Level level, Entity probedEntity) {
        AABB hitBox = probedEntity.getBoundingBox();
        List<VoxelShape> blockShapes = collect(level, probedEntity, hitBox.inflate(REACH));
        if (blockShapes.isEmpty()) return 0;

        int mask = 0;
        for (Direction direction : DIRECTIONS) {
            if (blocked(hitBox,blockShapes, direction)) mask |= 1 << direction.ordinal();
        }

        return mask;
    }

    // same but just one direction, cheaper
    public static boolean touches(Level level, Entity probedEntity, Direction direction) {
        AABB hitBox=probedEntity.getBoundingBox();
        AABB probeBox = hitBox.expandTowards(
                direction.getStepX() * REACH,
                direction.getStepY()*REACH,
                direction.getStepZ() * REACH);

        List<VoxelShape> blockShapes = collect(level, probedEntity, probeBox);
        return !blockShapes.isEmpty() && blocked(hitBox, blockShapes, direction);
    }

    public static boolean has(int mask, Direction direction) {
        return (mask & (1 << direction.ordinal())) != 0;
    }


    private static List<VoxelShape> collect(Level level,Entity probedEntity, AABB area) {
        List<VoxelShape> collectedShapes = new ArrayList<>(4);
        for (VoxelShape shape : level.getBlockCollisions(probedEntity, area)) collectedShapes.add(shape);
        return collectedShapes;
    }
    // asks vanilla collision how far the box could move 0.03 toward that side. if it can move less than that (minus epsilon) something is in the way
    private static boolean blocked(AABB hitBox, List<VoxelShape> blockShapes, Direction direction) {
        double wantedMove = REACH * direction.getAxisDirection().getStep();
        double allowedMove = Shapes.collide(direction.getAxis(), hitBox, blockShapes, wantedMove);
        return Math.abs(allowedMove) < REACH - EPSILON;
    }
}