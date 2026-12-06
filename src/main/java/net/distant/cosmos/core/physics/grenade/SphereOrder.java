package net.distant.cosmos.core.physics.grenade;

import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.Vec3;

import java.util.Arrays;

final class SphereOrder {

    // each cell is packed in one int: 3 offsets with 7 bits each, +64 so negatives work. fits radius up to 63
    private static final int OFFSET_BIAS = 64;
    private static final int OFFSET_MASK = 0x7F;
    private static final int OFFSET_BITS = 7;
    private static final double DISTANCE_SCALE = 256.0;

    private final int[] cells;
    private final float[] distancesSq;

    private SphereOrder(int[] cells, float[] distancesSq) {
        this.cells = cells;
        this.distancesSq = distancesSq;
    }

    // makes a list of every cell in a sphere sorted by distance from the center, so the eater can walk from the middle outward
    // sort key = distance * 256 in the top 32 bits + the index in the low bits, so one sort on a long[] does it
    // float precision is enough, only used for ordering
    static SphereOrder around(Vec3 center, BlockPos origin, double radius) {
        int reach = (int) Math.ceil(radius) + 1;
        int side = reach * 2 + 1;
        double radiusSq = radius * radius;

        double localX = center.x - origin.getX();
        double localY = center.y - origin.getY();
        double localZ = center.z - origin.getZ();

        int[] packedOffsets  = new int[side * side*side];
        long[] sortKeys = new long[packedOffsets.length];
        int count = 0;

        for(int deltaX = -reach; deltaX <= reach; deltaX++){
            for (int deltaY = -reach; deltaY <= reach; deltaY++) {
                for (int deltaZ = -reach; deltaZ <= reach; deltaZ++) {
                    double centerToCellX = deltaX + 0.5 - localX;
                    double centerToCellY = deltaY + 0.5 - localY;
                    double centerToCellZ = deltaZ + 0.5 - localZ;
                    double cellDistanceSq = centerToCellX * centerToCellX + centerToCellY * centerToCellY + centerToCellZ*centerToCellZ;
                    if (cellDistanceSq > radiusSq) continue;

                    packedOffsets[count] = pack(deltaX, deltaY, deltaZ);
                    sortKeys[count]=((long) (cellDistanceSq * DISTANCE_SCALE) << 32) | count;
                    count++;
                }
            }
        }

        Arrays.sort(sortKeys, 0, count);

        int[] cells = new int[count];
        float[] distancesSq = new float[count];
        for (int i = 0; i < count; i++) {
            cells[i] = packedOffsets[(int) (sortKeys[i] & 0xFFFFFFFFL)];
            distancesSq[i] = (float) ((sortKeys[i] >>> 32) / DISTANCE_SCALE);
        }

        return new SphereOrder(cells, distancesSq);
    }

    int size() {
        return cells.length;
    }

    float distanceSq(int cellIndex) {
        return distancesSq[cellIndex];
    }

    // binary search, first index with distance >= the given one
    int firstAtLeast(double minDistanceSq) {
        int low=0;
        int high = distancesSq.length;

        while (low < high) {
            int mid = (low+high) >>> 1;
            if (distancesSq[mid] < minDistanceSq) {
                low = mid + 1;
            }else{
                high = mid;
            }
        }
        return low;
    }
    // unpacks the cell and offsets it by the origin
    void positionAt(int cellIndex, BlockPos origin, BlockPos.MutableBlockPos target) {
        int packedCell = cells[cellIndex];
        target.set(
                origin.getX() + (packedCell & OFFSET_MASK) - OFFSET_BIAS,
                origin.getY() + ((packedCell >> OFFSET_BITS) & OFFSET_MASK) - OFFSET_BIAS,
                origin.getZ() + ((packedCell >> (OFFSET_BITS*2)) & OFFSET_MASK) - OFFSET_BIAS);
    }

    private static int pack(int deltaX, int deltaY, int deltaZ) {
        return ((deltaX + OFFSET_BIAS) & OFFSET_MASK)
                | (((deltaY + OFFSET_BIAS) & OFFSET_MASK) << OFFSET_BITS)
                | (((deltaZ + OFFSET_BIAS) & OFFSET_MASK) << (OFFSET_BITS*2));
    }
}