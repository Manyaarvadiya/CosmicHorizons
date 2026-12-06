package net.distant.cosmos.core.suit.collision;

import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.border.WorldBorder;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.shapes.VoxelShape;

import java.util.ArrayList;
import java.util.List;

public final class CollisionObstacles {

    // world border shape is huge, clamp it so the math doesnt blow up
    private static final double SHAPE_LIMIT = 1.0E7D;

    private CollisionObstacles(){
    }

    public static List<AABB> gather(Entity entity, AABB region) {
        Level currentLevel = entity.level();
        List<AABB> obstacles = new ArrayList<>();

        for(VoxelShape shape : currentLevel.getBlockCollisions(entity, region)){
            addShape(obstacles, shape);
        }

        // entities like boats block too
        for (VoxelShape shape : currentLevel.getEntityCollisions(entity, region)){
            addShape(obstacles, shape);
        }

        WorldBorder border  = currentLevel.getWorldBorder();
        // border only counts when were near it
        if (border.isInsideCloseToBorder(entity, region)){
            addShape(obstacles, border.getCollisionShape());
        }

        return obstacles;
    }

    private static void addShape(List<AABB> obstacles, VoxelShape shape) {
        for (AABB blockCollisionBox : shape.toAabbs()){
            obstacles.add(new AABB(
                    Mth.clamp(blockCollisionBox.minX, -SHAPE_LIMIT, SHAPE_LIMIT),
                    Mth.clamp(blockCollisionBox.minY, -SHAPE_LIMIT, SHAPE_LIMIT),
                    Mth.clamp(blockCollisionBox.minZ,-SHAPE_LIMIT, SHAPE_LIMIT),
                    Mth.clamp(blockCollisionBox.maxX, -SHAPE_LIMIT, SHAPE_LIMIT),
                    Mth.clamp(blockCollisionBox.maxY, -SHAPE_LIMIT, SHAPE_LIMIT),
                    Mth.clamp(blockCollisionBox.maxZ, -SHAPE_LIMIT, SHAPE_LIMIT)
            ));
        }
    }
}
