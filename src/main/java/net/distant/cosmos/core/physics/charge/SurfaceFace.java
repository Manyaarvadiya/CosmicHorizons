package net.distant.cosmos.core.physics.charge;

import net.minecraft.core.Direction;

enum SurfaceFace {
    DOWN,
    UP,
    POS_X,
    NEG_X,
    POS_Z,
    NEG_Z;

    // own enum instead of Direction so the sides are named by axis (POS_X ...) which made the orientation code easier to think about
    static SurfaceFace of(Direction direction) {
        return switch (direction) {
            case DOWN -> DOWN;
            case UP -> UP;
            case EAST -> POS_X;
            case WEST -> NEG_X;
            case SOUTH -> POS_Z;
            case NORTH -> NEG_Z;
        };
    }


    // the block direction that holds the charge up (the side it is stuck to)
    Direction supportDirection() {
        return switch (this) {
            case DOWN -> Direction.DOWN;
            case UP -> Direction.UP;
            case POS_X -> Direction.EAST;
            case NEG_X -> Direction.WEST;
            case POS_Z -> Direction.SOUTH;
            case NEG_Z -> Direction.NORTH;
        };
    }
}