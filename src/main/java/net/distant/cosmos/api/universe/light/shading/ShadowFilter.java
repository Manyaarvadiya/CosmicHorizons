package net.distant.cosmos.api.universe.light.shading;

public enum ShadowFilter {
    // box = 2x2 average out of a 3x3 patch
    BOX(3) {
        @Override
        public float sample(int[] patchLevels, boolean[] patchOpenFlags, int cellColumnU, int cellRowV) {
            int patchCellIndex = cellColumnU * 3 + cellRowV;
            int patchLevelSum=0;

            int count = 0;
            if (patchOpenFlags[patchCellIndex]) {
                patchLevelSum += patchLevels[patchCellIndex];
                count++;
            }

            if(patchOpenFlags[patchCellIndex+1]) {
                patchLevelSum += patchLevels[patchCellIndex + 1];
                count++;
            }
            if (patchOpenFlags[patchCellIndex+3]){
                patchLevelSum += patchLevels[patchCellIndex + 3];
                count++;
            }

            if(patchOpenFlags[patchCellIndex + 4]) {
                patchLevelSum += patchLevels[patchCellIndex + 4];
                count++;
            }
            // nothing open around, fall back to the middle cell
            return count == 0 ? patchLevels[center] : patchLevelSum / (float)count;
        }
    },

    // weights 1 3 3 1, a tent filter
    // tent = 4x4 of a 5x5 patch, weights 1 3 3 1 on each axis multiplied together
    TENT(5){
        private final int[] weights = {1, 3, 3, 1};

        @Override
        public float sample(int[] patchLevels, boolean[] patchOpenFlags, int cellColumnU, int cellRowV) {
            int weightedPatchSum = 0;
            int totalWeight = 0;
            for(int patchColumn = 0; patchColumn < 4; patchColumn++) {
                int columnStartIndex = (cellColumnU + patchColumn) * 5 + cellRowV;

                for(int patchRow = 0; patchRow < 4; patchRow++){
                    if(!patchOpenFlags[columnStartIndex + patchRow]) continue;
                    int weight = weights[patchColumn] * weights[patchRow];
                    weightedPatchSum += patchLevels[columnStartIndex + patchRow] * weight;
                    totalWeight += weight;
                }
            }
            return totalWeight == 0 ? patchLevels[center] : weightedPatchSum / (float) totalWeight;
        }
    };

    public final int patchSize;
    public final int patchMargin;
    public final int patchCellCount;
    final int center;

    ShadowFilter(int patchSize) {
        this.patchSize = patchSize;
        this.patchMargin = patchSize / 2;
        this.patchCellCount = patchSize*patchSize;
        this.center = patchCellCount / 2;
    }

    public abstract float sample(int[] patchLevels, boolean[] patchOpenFlags, int cellColumnU,int cellRowV);
}
