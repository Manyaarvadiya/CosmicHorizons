package net.distant.cosmos.api.universe.light.shading;
public enum BlockFace {
    // vanillaShade = the fixed per face brightness minecraft uses (down darkest, up full)
    DOWN(0,-1, 0, 0.5F),
    UP(0, 1, 0, 1.0F),
    NORTH(0, 0, -1, 0.8F),
    SOUTH(0, 0, 1, 0.8F),
    WEST(-1, 0, 0, 0.6F),
    EAST(1, 0, 0, 0.6F);
    //EAST(1, 0, 0, 0.8F);

    private static final BlockFace[] VALUES = values();

    public final int stepX;
    public final int stepY;
    public final int stepZ;
    public final float vanillaShade;

    BlockFace(int stepX, int stepY, int stepZ, float vanillaShade) {
        this.stepX = stepX;
        this.stepY = stepY;
        this.stepZ = stepZ;
        this.vanillaShade = vanillaShade;
    }

    // dataValue is the ordinal
    public static BlockFace of(int faceOrdinal){
        return VALUES[faceOrdinal];
    }
}
