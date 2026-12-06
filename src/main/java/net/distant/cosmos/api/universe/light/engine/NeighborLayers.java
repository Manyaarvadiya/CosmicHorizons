package net.distant.cosmos.api.universe.light.engine;


import net.distant.cosmos.api.universe.light.engine.storage.ColumnGrid;
import net.distant.cosmos.api.universe.light.engine.storage.NibbleLayer;

import java.util.Arrays;

final class NeighborLayers {
    static final int INTERIOR = 13;
    // 3x3x3 block of sections around the one being lit, only the upstream ones get filled as before
    private final NibbleLayer[] layers = new NibbleLayer[27];
    private boolean allOpen;
    private boolean allDark;

    void gather(ColumnGrid columnGrid, RayGeometry rayGeometry, int sectionX, int sectionY, int sectionZ) {
        Arrays.fill(layers,null);
        allOpen = true;
        allDark = true;
        SectionOffsets upstreamOffsets = rayGeometry.upstream();
        MarchAxis marchAxis = rayGeometry.marchAxis();
        for(int offsetIndex = 0; offsetIndex < upstreamOffsets.size; offsetIndex++) {
            long sectionKey = marchAxis.sectionOffset(sectionX, sectionY, sectionZ, upstreamOffsets.along[offsetIndex], upstreamOffsets.lateralP[offsetIndex], upstreamOffsets.lateralQ[offsetIndex]);
            NibbleLayer neighborLayer = columnGrid.layer(sectionKey);
            layers[upstreamOffsets.slot[offsetIndex]] = neighborLayer;
            // null layer means that neighbour is fully lit (or not there), anything else breaks allOpen
            if(neighborLayer != null) allOpen = false;
            if (neighborLayer != NibbleLayer.DARK) allDark = false;
        }
    }

    boolean allOpen(){
        return allOpen;
    }

    boolean allDark(){
        return allDark;
    }

    int level(int slot, int neighborLayerIndex) {
        return NibbleLayer.levelAt(layers[slot], neighborLayerIndex);
    }
}
