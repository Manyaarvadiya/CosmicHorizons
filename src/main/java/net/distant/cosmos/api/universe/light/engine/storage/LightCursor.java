package net.distant.cosmos.api.universe.light.engine.storage;

public final class LightCursor {

    // remembers the last column looked up so a run of nearby samples skips the grid now
    private LightColumn lastColumn;
    private int lastChunkX;
    private int lastChunkZ;
    private boolean hasLastLookup;

    public void reset() {
        hasLastLookup = false;
        lastColumn =null;
    }

    public LightColumn lookup(ColumnGrid columnGrid, int wantedChunkX, int wantedChunkZ) {
        if (!hasLastLookup || wantedChunkX != lastChunkX || wantedChunkZ != lastChunkZ){
            lastColumn = columnGrid.get(wantedChunkX, wantedChunkZ);
            lastChunkX = wantedChunkX;
            lastChunkZ = wantedChunkZ;
            hasLastLookup = true;
        }
        return lastColumn;
    }
}
