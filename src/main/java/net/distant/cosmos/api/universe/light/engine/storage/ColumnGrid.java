package net.distant.cosmos.api.universe.light.engine.storage;

import java.util.concurrent.atomic.AtomicReferenceArray;

public final class ColumnGrid {

    private static final int BITS = 7;
    private static final int MASK = (1 << BITS) - 1;

    // direct mapped table idea from reading how cpu caches work, no clue if its the best way for this
    // 128 x 128 table indexed by the low bits of chunk x / z, no real hashing
    private final AtomicReferenceArray<LightColumn> columnSlots = new AtomicReferenceArray<>(1 << (BITS*2));

    private static int slot(int chunkX, int chunkZ){
        return ((chunkZ & MASK) << BITS) | (chunkX & MASK);
    }

    // coords get checked since two far apart chunks can land in the same slot, otherwise you read the wrogn chunk
    public LightColumn get(int chunkX, int chunkZ) {
        LightColumn column = columnSlots.getAcquire(slot(chunkX,chunkZ));
        return column != null && column.chunkX() == chunkX && column.chunkZ() == chunkZ ? column : null;
    }

    public void put(LightColumn column) {
        columnSlots.setRelease(slot(column.chunkX(), column.chunkZ()), column);
    }

    public void remove(int chunkX, int chunkZ) {
        if(get(chunkX, chunkZ) != null) columnSlots.setRelease(slot(chunkX, chunkZ), null);
    }
    public boolean isStale(long sectionKey) {
        LightColumn column = get(SectionKey.x(sectionKey), SectionKey.z(sectionKey));
        if(column == null) return false;
        int sectionIndex = SectionKey.y(sectionKey) - column.minSection();
        return column.contains(sectionIndex) && column.isStale(sectionIndex);
    }

    public NibbleLayer layer(long sectionKey){
        LightColumn column=get(SectionKey.x(sectionKey), SectionKey.z(sectionKey));
        if(column == null) return null;
        int sectionIndex = SectionKey.y(sectionKey) - column.minSection();
        return column.contains(sectionIndex) ? column.layer(sectionIndex) : null;
    }
}
