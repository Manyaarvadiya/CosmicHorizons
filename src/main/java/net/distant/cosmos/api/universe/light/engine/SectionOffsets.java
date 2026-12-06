package net.distant.cosmos.api.universe.light.engine;

final class SectionOffsets {

    final int size;
    final int[] along;
    final int[] lateralP;
    final int[] lateralQ;

    // index into the 3x3x3 neighbour array, see NeighborLayers
    final int[] slot;

    private SectionOffsets(int size, int[] along, int[] lateralP, int[] lateralQ,int[] slot) {
        this.size = size;
        this.along = along;
        this.lateralP = lateralP;
        this.lateralQ = lateralQ;
        this.slot = slot;
    }

    static SectionOffsets of(int stepAlongAxis, int signAlongP, int signAlongQ){
        // lateral axis only gets a second offset if the ray actually leans that way
        int countP = signAlongP == 0 ? 1 : 2;
        int countQ = signAlongQ == 0 ? 1 : 2;
        int capacity= 2 * countP * countQ;
        int[] deltaAlong = new int[capacity];
        int[] deltaP = new int[capacity];
        int[] deltaQ = new int[capacity];

        int[] slot = new int[capacity];
        int size = 0;
        for(int i = 0; i < 2; i++){
            int along = i == 0 ? 0 : stepAlongAxis;
            for (int j = 0; j < countP; j++) {
                int lateralP = j == 0 ? 0 : signAlongP;

                for(int k = 0; k < countQ; k++){
                    int lateralQ = k == 0 ? 0 : signAlongQ;

                    // skip the section itself
                    if ((along | lateralP | lateralQ) == 0) continue;
                    deltaAlong[size] = along;
                    deltaP[size] = lateralP;
                    deltaQ[size] = lateralQ;

                    slot[size] = (along + 1) * 9 + (lateralP + 1) * 3 + (lateralQ + 1);
                    size++;
                }
            }
        }
        return new SectionOffsets(size, deltaAlong, deltaP, deltaQ, slot);
    }
}
