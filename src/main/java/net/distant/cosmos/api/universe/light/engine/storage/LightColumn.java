package net.distant.cosmos.api.universe.light.engine.storage;

import java.util.concurrent.atomic.AtomicReferenceArray;

// light of one chunk column, one nibble layer per section in an atomic array so the render thread can read while the engine writes
// plus bitsets for stale / force marked sections
public final class LightColumn {

    private final int chunkX;
    private final int chunkZ;
    private final int minSection;
    private final AtomicReferenceArray<NibbleLayer> layers;

    private final long[] staleBits;
    private final long[] forcedBits;
    private int staleCount;
    public LightColumn(int chunkX, int chunkZ, int minSection, int sectionCount) {
        this.chunkX = chunkX;
        this.chunkZ = chunkZ;
        this.minSection = minSection;
        this.layers = new AtomicReferenceArray<>(sectionCount);
        int wordCount = (sectionCount + 63) >> 6;
        this.staleBits = new long[wordCount];
        this.forcedBits = new long[wordCount];
    }

    public int chunkX(){
        return chunkX;
    }
    public int chunkZ(){
        return chunkZ;
    }

    public int minSection() {
        return minSection;
    }

    public int sectionCount() {
        return layers.length();
    }

    public boolean contains(int sectionIndex){
        return sectionIndex >= 0 && sectionIndex < layers.length();
    }


    // outside the column or no layer = full light
    public int level(int blockX, int blockY, int blockZ){
        int sectionIndex = (blockY >> 4) - minSection;
        if (sectionIndex < 0 || sectionIndex >= layers.length()) return LightLevel.FULL;
        NibbleLayer layer = layers.getAcquire(sectionIndex);
        if(layer == null) return LightLevel.FULL;
        if (layer == NibbleLayer.DARK) return LightLevel.NONE;
        return layer.at(blockX & 15, blockY & 15, blockZ & 15);
    }

    public NibbleLayer layer(int sectionIndex){
        return layers.get(sectionIndex);
    }

    // release store so a reader never sees a half built layer
    public void publish(int sectionIndex, NibbleLayer layer){
        layers.setRelease(sectionIndex, layer);
    }

    public boolean markStale(int sectionIndex) {
        long bitFlag = 1L << sectionIndex;
        if((staleBits[sectionIndex >> 6] & bitFlag) != 0) return false;
        staleBits[sectionIndex >> 6] |= bitFlag;
        staleCount++;
        return true;
    }

    public boolean clearStale(int sectionIndex) {
        long bitFlag = 1L << sectionIndex;
        if ((staleBits[sectionIndex >> 6] & bitFlag) == 0) return false;
        staleBits[sectionIndex >> 6] &= ~bitFlag;
        staleCount--;
        return true;
    }

    public boolean isStale(int sectionIndex) {
        return (staleBits[sectionIndex >> 6] & (1L << sectionIndex)) != 0;
    }

    // bitset + TrailingZeros to find the first set bit fast
    // staleCount lets us skip the word scan when nothing is stale
    public int firstStale() {
        if (staleCount == 0) return -1;
        for (int wordIndex = 0; wordIndex < staleBits.length; wordIndex++) {
            if(staleBits[wordIndex] != 0) return (wordIndex << 6) + Long.numberOfTrailingZeros(staleBits[wordIndex]);
        }
        return -1;
    }

    // for the forced columns
    public void markForced(int sectionIndex){
        forcedBits[sectionIndex >> 6] |= 1L << sectionIndex;
    }

    public boolean clearForced(int sectionIndex) {
        long bitFlag = 1L << sectionIndex;
        boolean wasForced=(forcedBits[sectionIndex >> 6] & bitFlag) != 0;
        forcedBits[sectionIndex >> 6] &= ~bitFlag;
        return wasForced;
    }
}
