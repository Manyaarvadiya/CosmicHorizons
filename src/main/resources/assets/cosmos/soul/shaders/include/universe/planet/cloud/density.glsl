#ifndef COSMOS_CLOUD_DENSITY
#define COSMOS_CLOUD_DENSITY

#include "cosmos:universe/planet/cloud/varying"
#include "cosmos:universe/planet/cloud/params"
#include "cosmos:universe/planet/cloud/lattice"

uniform float Density;

float getCloudDensity(){
    // snaps to a 1/512 grid, scale is 512.00512 not 512
    // (the old square-instead-of-round squash of xz is gone, it folded the noise along the diagonals
    // and the fold stayed on the planet while the noise slid under it = cuts)
    // octave weights, contrast and the cell scale come from the vertex stage, they only depend on Size
    float weight1 = io.weightsA.x;
    float weight2 = io.weightsA.y;
    float weight3 = io.weightsA.z;
    float weight4 = io.weightsA.w;
    float weight5 = io.shapeTerms.x;
    float inverseWeightSum = io.shapeTerms.y;
    float contrast = io.shapeTerms.z;
    vec3 noisePos = floor(io.localpos * 512.00512) * 0.001953125 * io.shapeTerms.w;

    vec3 spunPos = noisePos;
#ifdef CLOUD_ANIMATED
    spunPos = vec3(
        noisePos.x * io.timeTerms.x + noisePos.z * io.timeTerms.y,
        noisePos.y,
        noisePos.z * io.timeTerms.x - noisePos.x * io.timeTerms.y
    );
#endif
    spunPos.x *= io.driftTerms.z;

    // how far each octave has walked through the lattice along z, whole multiples of the 256 wrap so it never pops
    vec3 zWalk = vec3(0.0);
#ifdef CLOUD_ANIMATED
    // slow slide along x / y plus the big one: walking through the lattice along z.
    // that is what makes the clouds grow, thin out and die in place instead of only drifting
    zWalk = vec3(0.0, 0.0, io.timeTerms.w);

    // two fetches give three independent noises, one per axis, so the warp can push in any direction
    // (the old one was a single noise added to x y z at once, that only ever pushed along the diagonal)
    vec3 warpPos = spunPos * 0.55 + io.warpOffset;
    vec2 warpFirst = latticeNoise(warpPos);
    float warpSecond = latticeNoise(warpPos * CLOUD_WARP_SECOND_SCALE + vec3(5.3, 1.7, 9.1)).x;
    spunPos += vec3(io.driftTerms.xy, 0.0) + (vec3(warpFirst, warpSecond) - 0.5) * CLOUD_WARP_STRENGTH;
#endif

    // when the coarse octaves already decide the pixel the fine ones are skipped, the result is identical
    float shapeSum = latticeNoise(spunPos + zWalk).x;
    if (weight1 > 0.0) shapeSum += latticeNoise(OCTAVE_MAP_1 * spunPos + OCTAVE_SHIFT_1 + zWalk).x * weight1;

    float densityLow = Density;
    float densityHigh = Density + 0.07;
#if CLOUD_OCTAVES >= 3
    // what the remaining octaves can still add at most, if even that cant reach the edge it is empty
    float stillToCome = weight2 + weight3 + weight4 + weight5;
    if (shapeOf(shapeSum + stillToCome, inverseWeightSum, contrast) < densityLow) return 0.0;
    if (shapeOf(shapeSum, inverseWeightSum, contrast) >= densityHigh) return 1.0;

    if (weight2 > 0.0) shapeSum += latticeNoise(OCTAVE_MAP_2 * spunPos + OCTAVE_SHIFT_2 + zWalk * 2.0).x * weight2;
#endif
#if CLOUD_OCTAVES >= 4
    // same check again, the tail is a lot lighter now so it fires for a good share of what is left
    stillToCome = weight3 + weight4 + weight5;
    if (shapeOf(shapeSum + stillToCome, inverseWeightSum, contrast) < densityLow) return 0.0;
    if (shapeOf(shapeSum, inverseWeightSum, contrast) >= densityHigh) return 1.0;

    if (weight3 > 0.0) shapeSum += latticeNoise(OCTAVE_MAP_3 * spunPos + OCTAVE_SHIFT_3 + zWalk * 2.0).x * weight3;
#endif
#if CLOUD_OCTAVES >= 5
    if (weight4 > 0.0) shapeSum += latticeNoise(OCTAVE_MAP_4 * spunPos + OCTAVE_SHIFT_4 + zWalk * 3.0).x * weight4;
#endif
#if CLOUD_OCTAVES >= 6
    if (weight5 > 0.0) shapeSum += latticeNoise(OCTAVE_MAP_5 * spunPos + OCTAVE_SHIFT_5 + zWalk * 3.0).x * weight5;
#endif

    float cloudShape = shapeOf(shapeSum, inverseWeightSum, contrast);
    float density = smoothstep(densityLow, densityHigh, cloudShape);
#if CLOUD_OCTAVES >= 4
    density = pow(density, 1.3);
    density = floor(density * 8.0) / 8.0;
#elif CLOUD_OCTAVES == 3
    density *= 0.62 + 0.38 * density;
    density = floor(density * 8.0) / 8.0;
#endif
    return density;
}

#endif
