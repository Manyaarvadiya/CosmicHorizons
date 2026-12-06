#ifndef COSMOS_CLOUD_BAKE_FIELD
#define COSMOS_CLOUD_BAKE_FIELD

#include "cosmos:universe/planet/cloud/params"
#include "cosmos:universe/planet/cloud/lattice"

// the whole cloud shape (everything density.glsl does before the Density threshold) as a function of the
// direction on the planet and the morph clock. same noise, same warp, same octave tables as the direct
// shader, it is just run once per texel of the atlas (3 times in a planet's life, one per keyframe of the
// ring, see params.glsl) instead of once per pixel of the screen every frame.
// spin is NOT in here: it is a rigid turn around y, so the draw shader turns the lookup instead and the
// bake does not have to be redone for it. wind is in here because it stretches x after the spin.

// 323 texels per unit of arc in a 512 face, so the octave fade sits lower than in the direct shader.
// smaller faces (farther planets) scale it down with the texel density, otherwise the fine octaves would
// only turn into speckle there
const float BAKE_FADE_START = 130.0;
const float BAKE_FADE_END = 290.0;
// near tier reference spread of the old fbm
const float BAKE_REF_SPREAD = 0.1143;

struct CloudOctaves {
    float weight1;
    float weight2;
    float weight3;
    float weight4;
    float weight5;
    float inverseWeightSum;
    float contrast;
    float baseFrequency;
};

float bakeOctaveWeight(float baseWeight, float baseFrequency, float octaveScale, float fadeScale) {
    float fade = clamp((BAKE_FADE_END * fadeScale - baseFrequency * octaveScale) / ((BAKE_FADE_END - BAKE_FADE_START) * fadeScale), 0.0, 1.0);
    float weight = baseWeight * fade;
    return weight < OCTAVE_MIN_WEIGHT ? 0.0 : weight;
}

CloudOctaves cloudOctaves(float size, float fadeScale) {
    CloudOctaves octaves;
    float baseFrequency = (4.0 / max(size, 0.001)) * CLOUD_FREQUENCY;
    octaves.baseFrequency = baseFrequency;
    octaves.weight1 = bakeOctaveWeight(0.55, baseFrequency, 2.0, fadeScale);
    octaves.weight2 = bakeOctaveWeight(0.3025, baseFrequency, 4.0, fadeScale);
    octaves.weight3 = bakeOctaveWeight(0.1664, baseFrequency, 8.0, fadeScale);
    octaves.weight4 = bakeOctaveWeight(0.0915, baseFrequency, 16.0, fadeScale);
    octaves.weight5 = bakeOctaveWeight(0.0503, baseFrequency, 32.0, fadeScale);
    float weightSum = 1.0 + octaves.weight1 + octaves.weight2 + octaves.weight3 + octaves.weight4 + octaves.weight5;
    float weightSquares = 1.0 + octaves.weight1 * octaves.weight1 + octaves.weight2 * octaves.weight2
                        + octaves.weight3 * octaves.weight3 + octaves.weight4 * octaves.weight4
                        + octaves.weight5 * octaves.weight5;
    octaves.inverseWeightSum = 1.0 / weightSum;
    octaves.contrast = clamp(BAKE_REF_SPREAD * weightSum / (OCTAVE_SPREAD_FACTOR * sqrt(weightSquares)), 0.6, 1.6);
    return octaves;
}

float bakedCloudShape(vec3 direction, float morphClock, float windStretch, CloudOctaves octaves) {
    // the mesh is a unit sphere, so the direction is the position
    vec3 spunPos = direction * octaves.baseFrequency;
    spunPos.x *= windStretch;

    vec2 slide = vec2(morphClock * 0.07, morphClock * 0.04);
    vec3 zWalk = vec3(0.0, 0.0, mod(morphClock * MORPH_Z_RATE, 256.0));
    vec3 warpOffset = vec3(slide, 0.0) * 0.55 + vec3(morphClock * 0.30, 0.0, morphClock * 0.10);

    vec3 warpPos = spunPos * 0.55 + warpOffset;
    vec2 warpFirst = latticeNoiseExact(warpPos);
    float warpSecond = latticeNoiseExact(warpPos * CLOUD_WARP_SECOND_SCALE + vec3(5.3, 1.7, 9.1)).x;
    spunPos += vec3(slide, 0.0) + (vec3(warpFirst, warpSecond) - 0.5) * CLOUD_WARP_STRENGTH;

    float shapeSum = latticeNoiseExact(spunPos + zWalk).x;
    if (octaves.weight1 > 0.0) shapeSum += latticeNoiseExact(OCTAVE_MAP_1 * spunPos + OCTAVE_SHIFT_1 + zWalk).x * octaves.weight1;
    if (octaves.weight2 > 0.0) shapeSum += latticeNoiseExact(OCTAVE_MAP_2 * spunPos + OCTAVE_SHIFT_2 + zWalk * 2.0).x * octaves.weight2;
    if (octaves.weight3 > 0.0) shapeSum += latticeNoiseExact(OCTAVE_MAP_3 * spunPos + OCTAVE_SHIFT_3 + zWalk * 2.0).x * octaves.weight3;
    if (octaves.weight4 > 0.0) shapeSum += latticeNoiseExact(OCTAVE_MAP_4 * spunPos + OCTAVE_SHIFT_4 + zWalk * 3.0).x * octaves.weight4;
    if (octaves.weight5 > 0.0) shapeSum += latticeNoiseExact(OCTAVE_MAP_5 * spunPos + OCTAVE_SHIFT_5 + zWalk * 3.0).x * octaves.weight5;

    return shapeOf(shapeSum, octaves.inverseWeightSum, octaves.contrast);
}

#endif
