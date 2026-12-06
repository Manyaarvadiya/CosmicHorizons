package net.distant.cosmos.api.universe.light.engine;

import net.distant.cosmos.api.universe.light.engine.storage.SectionKey;

public enum MarchAxis {

    // strideA = index stride along the march axis, strideP / strideQ = the two lateral ones
    // matches NibbleLayer.index (y << 8 | z << 4 | x) so x = 1, z = 16, y = 256
    X(0, 1, 2, 1, 256, 16),
    Y(1, 0, 2, 256, 1, 16),
    Z(2, 0, 1, 16, 1, 256);
    public final int axisIndex;
    public final int lateralP;
    public final int lateralQ;
    public final int strideA;
    public final int strideP;
    public final int strideQ;

    MarchAxis(int marchAxisIndex, int lateralP, int lateralQ,int strideA, int strideP, int strideQ){
        this.axisIndex = marchAxisIndex;
        this.lateralP = lateralP;
        this.lateralQ = lateralQ;
        this.strideA = strideA;
        this.strideP = strideP;
        this.strideQ = strideQ;
    }

    // whichever component of the ray is biggest becomes the axis we march along, ties go x then y
    public static MarchAxis dominant(float rayX, float rayY, float rayZ) {
        float absX = Math.abs(rayX);
        float absY = Math.abs(rayY);
        float absZ = Math.abs(rayZ);
        if(absX >= absY && absX >= absZ) return X;
        return absY >= absZ ? Y : Z;
    }

    public int along(int coordX, int coordY, int coordZ) {
        return switch (this) {
            case X -> coordX;
            case Y -> coordY;
            case Z -> coordZ;
        };
    }

    // offsetAlong = offset along the axis, offsetP / offsetQ = lateral offsets, put back into real x y z order here
    public long sectionOffset(int sectionX, int sectionY, int sectionZ, int offsetAlong, int offsetP, int offsetQ){
        return switch (this) {
            case X -> SectionKey.pack(sectionX + offsetAlong, sectionY+offsetP, sectionZ + offsetQ);
            case Y -> SectionKey.pack(sectionX + offsetP, sectionY + offsetAlong, sectionZ + offsetQ);
            case Z -> SectionKey.pack(sectionX + offsetP, sectionY + offsetQ, sectionZ + offsetAlong);
        };
    }
}
