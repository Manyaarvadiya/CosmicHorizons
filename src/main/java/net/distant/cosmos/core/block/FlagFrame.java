package net.distant.cosmos.core.block;

import net.minecraft.core.Direction;

// where one pole holds its cloth, in block pixels. the cloth is a banner turned on its side: the top edge of the banner is
// the edge on the pole and the banner runs out level from there. the local frame sits on the pole:
// x (bar) is the way the cloth reaches out, y (up) is across the cloth, z (n) points out of the front of the cloth
// the cloth waves along n
public record FlagFrame(double hx, double hy, double hz,
                        double bx, double by, double bz,
                        double ux, double uy, double uz,
                        double nx, double ny, double nz,
                        double clothZ) {
    // the banner is 20 wide and 40 long, turned on its side it would be 40 pixels out which is far too long, so it is shrunk
    public static final double CLOTH_SCALE = 0.4;
    public static final double LENGTH = 40 * CLOTH_SCALE;
    public static final double HEIGHT = 20 * CLOTH_SCALE;
    // the cloth starts just inside the pole so there is no gap and no visible edge where it joins
    public static final double START = 0.9;
    // puts the top of the rod 0.1 below the top of the pole (flush, but not on the same plane so it cannot flicker)
    public static final double HINGE_DEPTH = 32 - HEIGHT / 2 - 0.4;

    public static FlagFrame of(Direction facing, int u, int v, int rotation) {
        double[] h = FlagBlock.toBlock(facing, u * 4 + 2, v * 4 + 2, HINGE_DEPTH);

        // the cloth runs through the middle of the pole. neighbours in the grid are moved a hair apart so overlapping
        // cloth never z fights
        double clothZ = 0.08 * ((u + 2 * v) & 3);

        if (facing.getAxis().isVertical()) {
            // upright pole: the cloth reaches out level to the side and its front faces the player who placed it
            double rot = rotation * Math.PI / 8.0;
            double bx = Math.cos(rot);
            double bz = Math.sin(rot);
            return new FlagFrame(h[0], h[1], h[2], bx, 0, bz, 0, 1, 0, -bz, 0, bx, clothZ);
        }

        // sideways pole: the cloth lies level beside the pole, reaching out sideways, front facing up
        double fx = facing.getStepX();
        double fz = facing.getStepZ();
        return new FlagFrame(h[0], h[1], h[2], -fz, 0, fx, fx, 0, fz, 0, 1, 0, clothZ);
    }

    // local frame to block pixels
    public double[] toBlock(double x, double y, double z) {
        return new double[]{
                hx + x * bx + y * ux + z * nx,
                hy + x * by + y * uy + z * ny,
                hz + x * bz + y * uz + z * nz};
    }
}
