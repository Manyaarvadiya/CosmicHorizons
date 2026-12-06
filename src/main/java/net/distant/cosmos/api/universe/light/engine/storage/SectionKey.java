package net.distant.cosmos.api.universe.light.engine.storage;

public final class SectionKey {

    private SectionKey() {
    }

    // packing into a long, same approach as vanilla BlockPos.asLong
    // layout: x = top 22 bits, z = middle 22, y = low 20
    // bit math here is annoying as hell, double check befor changing anything
    // packed into one long, hashing 3 separate ints was slow
    public static long pack(int sectionX, int sectionY, int sectionZ) {
        return ((sectionX & 0x3FFFFFL) << 42) | (sectionY & 0xFFFFFL) | ((sectionZ & 0x3FFFFFL) << 20);
    }
    public static int x(long packedSectionKey) {
        return (int)(packedSectionKey >> 42);
    }

    // shift left then arithmetic shift right to get the sign back (negative y sections)
    public static int y(long packedSectionKey){
        return (int) (packedSectionKey << 44 >> 44);
    }

    public static int z(long packedSectionKey) {
        return (int)(packedSectionKey << 22 >> 42);
    }
}
