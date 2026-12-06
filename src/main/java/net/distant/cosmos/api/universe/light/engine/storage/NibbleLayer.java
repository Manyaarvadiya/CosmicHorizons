package net.distant.cosmos.api.universe.light.engine.storage;

public final class NibbleLayer {

    public static final int SIZE = 2048;
    // shared marker for a fully dark section, compared by reference so dont make a second one or the == checks go to hell
    public static final NibbleLayer DARK = new NibbleLayer(new byte[SIZE]);

    private final byte[] nibbleBytes;

    public NibbleLayer(byte[] nibbleBytes) {
        this.nibbleBytes = nibbleBytes;
    }

    public static int index(int localX, int localY, int localZ) {
        return localY << 8 | localZ << 4 | localX;
    }

    // null layer = full light, DARK = none
    public static int levelAt(NibbleLayer layer, int nibbleIndex){
        if(layer == null) return LightLevel.FULL;
        if (layer == DARK) return LightLevel.NONE;
        return layer.at(nibbleIndex);
    }

    // same layout vanilla uses for its light data (2 values per byte)
    // two levels per byte, even index is the low nibble
    public int at(int nibbleIndex) {
        return (nibbleBytes[nibbleIndex >> 1] >> ((nibbleIndex & 1) << 2)) & 15;
    }
    public int at(int localX, int localY, int localZ){
        return at(index(localX, localY, localZ));
    }
    public byte[] nibbleBytes() {
        return nibbleBytes;
    }
}
