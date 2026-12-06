package net.distant.cosmos.api.universe.light.engine;

import net.distant.cosmos.api.universe.light.SectionOpacity;
import net.distant.cosmos.api.universe.light.engine.storage.LightLevel;
import net.distant.cosmos.api.universe.light.engine.storage.NibbleLayer;

import java.util.Arrays;

final class SectionPropagator {

    // one byte per block while working, packed to nibbles at the end
    private final byte[] cellLevels = new byte[4096];
    private final byte[] packedNibbles = new byte[NibbleLayer.SIZE];

    // returns null = fully lit, DARK = fully unlit, otherwise a real layer
    NibbleLayer propagate(RayGeometry rayGeometry,SectionOpacity sectionOpacity, boolean isEmptySpace, boolean isSolidBlock,
                          NeighborLayers upstreamLayers, int sectionOriginAlongAxis, NibbleLayer previousLayer) {
        // fully opaque blocks everything, fully dark upstream has nothing to pass on
        if(isSolidBlock || upstreamLayers.allDark()) return NibbleLayer.DARK;
        boolean occluding = !isEmptySpace && sectionOpacity.hasOccluders();
        if (!occluding && upstreamLayers.allOpen()) return null;

        MarchAxis marchAxis = rayGeometry.marchAxis();
        int stepDirection = rayGeometry.stepDirection();
        int strideA = marchAxis.strideA;
        int strideP = marchAxis.strideP;
        int strideQ = marchAxis.strideQ;
        // uniform sections (all full / all dark) dont need a layer allocated
        boolean everyCellFull = true;
        boolean everyCellDark = true;

        // ray marching per section, adapted from voxel lighting techniques
        // walk from the upstream side to the downstream side so every cell reads a value thats already done
        for(int i = 0; i < 16; i++) {
            int localAlong = stepDirection > 0 ? 15 - i : i;
            int along = sectionOriginAlongAxis + localAlong;

            int shiftP = rayGeometry.shiftP(along);
            int shiftQ = rayGeometry.shiftQ(along);

            int srcAlong = localAlong+stepDirection;

            // 0 / 1 / 2 = below / inside / above this section, times 9 for the neighbour slot
            int slotA = (srcAlong < 0 ? 0 : srcAlong > 15 ? 2 : 1) * 9;
            int srcOffsetA = (srcAlong & 15) * strideA;
            int cellOffsetA = localAlong * strideA;

            for (int localP=0; localP < 16; localP++){
                int srcP = localP+shiftP;
                int slotP=(srcP < 0 ? 0 : srcP > 15 ? 2 : 1) * 3;
                int srcOffP = srcOffsetA + (srcP & 15) * strideP;
                int cellOffP = cellOffsetA + localP * strideP
                        ;
                for(int localQ = 0; localQ < 16; localQ++){
                    int srcQ=localQ + shiftQ;
                    int neighborSlot = slotA + slotP + (srcQ < 0 ? 0 : srcQ > 15 ? 2 : 1);
                    int sourceCellIndex = srcOffP + (srcQ & 15) * strideQ;

                    // inside this section read our own cells, otherwise ask the neighbour layer
                    int cellLevel = neighborSlot == NeighborLayers.INTERIOR ? cellLevels[sourceCellIndex] : upstreamLayers.level(neighborSlot, sourceCellIndex);
                    int cellIndex = cellOffP + localQ * strideQ;

                    if(occluding && cellLevel > 0){
                        cellLevel -= sectionOpacity.opacityAt(cellIndex & 15, cellIndex >> 8, (cellIndex >> 4) & 15);
                        if (cellLevel < 0) cellLevel = 0;
                    }

                    cellLevels[cellIndex] = (byte)cellLevel;

                    if (cellLevel != LightLevel.FULL) everyCellFull = false;
                    if(cellLevel != LightLevel.NONE) everyCellDark =false;
                }
            }
        }

        // allOpen / full early outs, an empty section skips the whole 4096 loop
        if (everyCellFull) return null;
        if(everyCellDark) return NibbleLayer.DARK;
        pack();

        // same data as before -> hand back the old object so the caller sees no change
        if(previousLayer != null && previousLayer != NibbleLayer.DARK && Arrays.equals(previousLayer.nibbleBytes(), packedNibbles)) return previousLayer;
        return new NibbleLayer(packedNibbles.clone());
    }

    // two cells per byte, even index in the low nibble
    private void pack(){
        for (int i = 0; i < NibbleLayer.SIZE; i++) {
            packedNibbles[i] = (byte) (cellLevels[i << 1] | (cellLevels[(i << 1) + 1] << 4));
        }
    }
}
