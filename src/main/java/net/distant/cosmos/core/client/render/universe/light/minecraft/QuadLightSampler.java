package net.distant.cosmos.core.client.render.universe.light.minecraft;

import net.distant.cosmos.api.universe.light.LightField;
import net.distant.cosmos.api.universe.light.engine.storage.LightCursor;
import net.distant.cosmos.api.universe.light.engine.storage.LightLevel;
import net.distant.cosmos.api.universe.light.shading.BlockFace;
import net.distant.cosmos.api.universe.light.shading.FaceShading;
import net.distant.cosmos.api.universe.light.shading.ShadowFilter;
import net.distant.cosmos.api.universe.light.shading.SkyLightPacking;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.BlockGetter;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

@OnlyIn(Dist.CLIENT)
public final class QuadLightSampler {

    // 5x5 is the biggest patch (tent filter)
    private static final int MAX_CELLS = 25;

    // one scratch per thread, chunk meshing runs on a bunch of worker threads and allocating this per quad was wastefull as hell
    private static final ThreadLocal<Scratch> SCRATCH = ThreadLocal.withInitial(Scratch::new);

    private static final class Scratch {
        final int[] cell = new int[3];
        final int[] lights = new int[4];
        final int[] levels = new int[MAX_CELLS];
        final boolean[] open = new boolean[MAX_CELLS];
        final LightCursor cursor = new LightCursor();
        final BlockPos.MutableBlockPos samplePos = new BlockPos.MutableBlockPos();
    }

    private QuadLightSampler() {
    }

    // returns the 4 corner lights with sky replaced by sun light, array is reused so dont hold on to it
    public static int[] shade(LightField lightField, ShadowFilter shadowFilter, BlockGetter blockReaderLevel, BlockPos blockOrigin,
                              Direction face, int[] vertices, int cornerLight0, int cornerLight1, int cornerLight2, int cornerLight3) {
        return shadeQuad(lightField, shadowFilter, blockReaderLevel, blockOrigin, face, vertices, null, cornerLight0, cornerLight1, cornerLight2, cornerLight3);
    }

    // same as shade but the corners come as x y z floats per vertex (12 floats), embeddium hands us its quads like that instead of the raw baked ints
    public static int[] shadeFromPositions(LightField lightField, ShadowFilter shadowFilter, BlockGetter blockReaderLevel, BlockPos blockOrigin,
                                           Direction face, float[] vertexPositions, int cornerLight0, int cornerLight1, int cornerLight2, int cornerLight3) {
        return shadeQuad(lightField, shadowFilter, blockReaderLevel, blockOrigin, face, null, vertexPositions, cornerLight0, cornerLight1, cornerLight2, cornerLight3);
    }

    private static int[] shadeQuad(LightField lightField, ShadowFilter shadowFilter, BlockGetter blockReaderLevel, BlockPos blockOrigin,
                                   Direction face, int[] vertices, float[] vertexPositions, int cornerLight0, int cornerLight1, int cornerLight2, int cornerLight3) {
        Scratch threadScratch = SCRATCH.get();
        int[] outLights = threadScratch.lights;

        outLights[0] = cornerLight0;
        outLights[1] = cornerLight1;
        outLights[2] = cornerLight2;
        outLights[3] = cornerLight3;
        BlockFace blockFace = BlockFace.of(face.get3DDataValue());

        float sunFacingFactor=FaceShading.sunFactor(blockFace, lightField.directionX(), lightField.directionY(), lightField.directionZ());
        // face looks away from the sun, no sky light at all and we can skip the sampling
        if (sunFacingFactor <= 0.0F) {
            for (int vertexIndex=0; vertexIndex < 4; vertexIndex++) outLights[vertexIndex] = SkyLightPacking.withSky(outLights[vertexIndex], 0.0F);
            return outLights;
        }

        int[] cellCoords = threadScratch.cell;
        int[] patchLevels = threadScratch.levels;
        boolean[] patchOpenFlags = threadScratch.open;
        LightCursor lightCursor = threadScratch.cursor;
        BlockPos.MutableBlockPos samplePos = threadScratch.samplePos;
        lightCursor.reset();

        int patchSize = shadowFilter.patchSize;
        int faceAxisIndex = face.getAxis().ordinal();

        // the two axes along the face, (axis + 1) % 3 and +2 wraps around x y z
        // there is defo a better way using matricies but differentiation is fine
        int tangentAxisU = (faceAxisIndex + 1) % 3;
        int tangentAxisV = (faceAxisIndex + 2) % 3;
        cellCoords[0] = blockOrigin.getX();

        cellCoords[1] = blockOrigin.getY();
        cellCoords[2] = blockOrigin.getZ();

        // sample the layer of blocks just outside the face
        int layerAlongNormal = cellCoords[faceAxisIndex] + face.getAxisDirection().getStep();
        int startU=cellCoords[tangentAxisU] - shadowFilter.patchMargin;
        int startV = cellCoords[tangentAxisV] - shadowFilter.patchMargin;

        boolean patchAllFull = true;
        boolean patchAllDark = true;
        for(int i = 0; i < patchSize; i++) {
            for (int j = 0; j < patchSize; j++) {
                cellCoords[faceAxisIndex] = layerAlongNormal;

                cellCoords[tangentAxisU] = startU + i;
                cellCoords[tangentAxisV] = startV + j;
                int cellLevel = lightField.level(cellCoords[0], cellCoords[1], cellCoords[2], lightCursor);
                patchLevels[i*patchSize + j] = cellLevel;
                if(cellLevel != LightLevel.FULL) patchAllFull=false;

                if (cellLevel != LightLevel.NONE) patchAllDark = false;
            }
        }

        // flat patch, filtering would give the same number anyway
        if(patchAllFull || patchAllDark){
            float flatSunLevel = patchAllFull ? LightLevel.FULL*sunFacingFactor : 0.0F;

            for (int vertexIndex = 0; vertexIndex < 4; vertexIndex++) outLights[vertexIndex] = SkyLightPacking.withSky(outLights[vertexIndex], flatSunLevel);
            return outLights;
        }

        // which cells are open air, solid ones get ignored by the filter so walls dont darken the edge
        for(int i = 0; i < patchSize; i++) {
            for (int j = 0; j < patchSize; j++){
                cellCoords[faceAxisIndex] = layerAlongNormal;
                cellCoords[tangentAxisU]=startU + i;
                cellCoords[tangentAxisV] = startV + j;
                samplePos.set(cellCoords[0], cellCoords[1], cellCoords[2]);
                patchOpenFlags[i*patchSize + j] = !blockReaderLevel.getBlockState(samplePos).isSolidRender(blockReaderLevel, samplePos);
            }
        }

        for (int vertexIndex = 0; vertexIndex < 4; vertexIndex++) {
            int cornerU;
            int cornerV;
            if (vertexPositions != null) {
                cornerU = cornerOfFloat(vertexPositions[vertexIndex*3 + tangentAxisU]);
                cornerV = cornerOfFloat(vertexPositions[vertexIndex*3 + tangentAxisV]);
            } else {
                // 8 ints per vertex in baked quad data (hardcoded, matches vanilla block format)
                int vertexIntOffset = vertexIndex*8;
                cornerU = corner(vertices[vertexIntOffset + tangentAxisU]);
                cornerV = corner(vertices[vertexIntOffset + tangentAxisV]);
            }
            outLights[vertexIndex] = SkyLightPacking.withSky(outLights[vertexIndex], shadowFilter.sample(patchLevels, patchOpenFlags, cornerU, cornerV) * sunFacingFactor);
        }
        return outLights;
    }
    private static int cornerOfFloat(float position) {
        int roundedCorner = Math.round(position);
        return roundedCorner < 0 ? 0 : Math.min(roundedCorner, 1);
    }

    // vertex position is stored as float bits, rounding gives 0 or 1 = which side of the block the corner is on
    private static int corner(int rawFloatBits) {
        int roundedCorner = Math.round(Float.intBitsToFloat(rawFloatBits));
        return roundedCorner < 0 ? 0 : Math.min(roundedCorner, 1);
    }
}
