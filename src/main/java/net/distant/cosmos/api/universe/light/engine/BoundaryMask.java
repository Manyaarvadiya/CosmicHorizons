package net.distant.cosmos.api.universe.light.engine;

import net.distant.cosmos.api.universe.light.engine.storage.NibbleLayer;

final class BoundaryMask {

    // one bit per section face, used to know which neighbour sections need a remesh
    static final int MINUS_X = 1;
    static final int PLUS_X =2;
    static final int MINUS_Y = 4;
    static final int PLUS_Y = 8;
    static final int MINUS_Z = 16;
    static final int PLUS_Z = 32;
    static final int ALL = 63;

    // how many block layers in from each face we look at
    static final int DEPTH = 2;

    private BoundaryMask(){
    }

    // null layer = fully lit, DARK = fully unlit, so those two against each other = everything changed
    static int between(NibbleLayer oldLayer, NibbleLayer newLayer) {
        if (oldLayer == newLayer) return 0;
        if ((oldLayer == null && newLayer == NibbleLayer.DARK) || (oldLayer == NibbleLayer.DARK && newLayer == null)) return ALL;
        int changedFaceMask = 0;
        for(int lateralA = 0; lateralA < 16; lateralA++) {
            for (int lateralB = 0; lateralB < 16; lateralB++) {
                for(int inset = 0; inset < DEPTH; inset++) {
                    int farCoord = 15 - inset;
                    if (differs(oldLayer, newLayer, NibbleLayer.index(inset, lateralA, lateralB))) changedFaceMask |= MINUS_X;
                    if(differs(oldLayer, newLayer, NibbleLayer.index(farCoord, lateralA, lateralB))) changedFaceMask |= PLUS_X;
                    if(differs(oldLayer, newLayer, NibbleLayer.index(lateralA, inset, lateralB))) changedFaceMask |= MINUS_Y;
                    if(differs(oldLayer, newLayer, NibbleLayer.index(lateralA, farCoord, lateralB))) changedFaceMask |= PLUS_Y;
                    if(differs(oldLayer, newLayer, NibbleLayer.index(lateralA, lateralB, inset))) changedFaceMask |= MINUS_Z;
                    if (differs(oldLayer, newLayer, NibbleLayer.index(lateralA, lateralB, farCoord))) changedFaceMask |= PLUS_Z;
                }
            }
            // all six already set, no point looping the rest
            if (changedFaceMask == ALL) return ALL;
        }
        return changedFaceMask;
    }

    static int edges(int sectionLocalX, int sectionLocalY, int sectionLocalZ) {
        int nearEdgeMask = 0;
        if (sectionLocalX < DEPTH) nearEdgeMask |= MINUS_X;
        if (sectionLocalX >= 16 - DEPTH) nearEdgeMask |= PLUS_X;
        if (sectionLocalY < DEPTH) nearEdgeMask |= MINUS_Y;
        if (sectionLocalY >= 16 - DEPTH) nearEdgeMask |= PLUS_Y;
        if (sectionLocalZ < DEPTH) nearEdgeMask |= MINUS_Z;
        if(sectionLocalZ >= 16 - DEPTH) nearEdgeMask |= PLUS_Z;
        return nearEdgeMask;
    }

    private static boolean differs(NibbleLayer layerA, NibbleLayer layerB, int boundaryCellIndex) {
        return NibbleLayer.levelAt(layerA, boundaryCellIndex) != NibbleLayer.levelAt(layerB, boundaryCellIndex);
    }
}