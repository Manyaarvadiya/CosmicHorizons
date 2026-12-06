package net.distant.cosmos.api.universe.light.engine.storage;

public final class ChunkKey {

    private ChunkKey(){}

    // mask x and z first or a negative one sign extends and wrecks the other half
    public static long pack(int chunkX, int chunkZ) {
        return (chunkX & 0xFFFFFFFFL) | ((chunkZ & 0xFFFFFFFFL) << 32);
    }

    public static int x(long packedChunkKey){
        return (int)packedChunkKey;
    }

    public static int z(long packedChunkKey) {
        return (int) (packedChunkKey >>> 32);
    }
}
