#version 330 core
#define STAGE_VERTEX
#include "cosmos:universe/planet/cloud/varying"
#ifdef CLOUD_ANIMATED
#include "cosmos:common/time"
#endif

in vec3 Position;

uniform mat4 ModelViewMat;
uniform mat4 ProjMat;
uniform mat3 ViewNormalMat;
#ifndef CLOUD_BAKED
uniform float Wind;
uniform float Size;
#endif
#ifdef CLOUD_ANIMATED
uniform float Speed;
uniform float Morph;
#endif

float octaveFade(float baseFrequency, float octaveScale) {
    return clamp((OCTAVE_FADE_END - baseFrequency * octaveScale) / (OCTAVE_FADE_END - OCTAVE_FADE_START), 0.0, 1.0);
}

float keepOrDrop(float weight) {
    return weight < OCTAVE_MIN_WEIGHT ? 0.0 : weight;
}

void main() {
    io.localpos = Position;
    io.normal = normalize(ViewNormalMat * normalize(Position));

#ifdef CLOUD_BAKED
    // baked variant: the field comes out of the atlas, what is left is the spin and where the keyframe ring is.
    // the same on every vertex, so the wrap of the mod can not show up in the interpolation
    float bakedSpinAngle = SS_GameTime * Speed * 0.02;
    float bakedMorphClock = SS_GameTime * Speed * Morph;
    float ringPosition = mod(bakedMorphClock * RING_PER_CLOCK, 3.0);
    float morphMoves = abs(Speed * Morph) > 0.0 ? 1.0 : 0.0;
    io.timeTerms = vec4(cos(bakedSpinAngle), sin(bakedSpinAngle), ringPosition, morphMoves);
#else
    // octave weights after the fade, the first one always stays
    float baseFrequency = (4.0 / Size) * CLOUD_FREQUENCY;
    float weight1 = keepOrDrop(0.55 * octaveFade(baseFrequency, 2.0));
    float weight2 = 0.0;
    float weight3 = 0.0;
    float weight4 = 0.0;
    float weight5 = 0.0;
#if CLOUD_OCTAVES >= 3
    weight2 = keepOrDrop(0.3025 * octaveFade(baseFrequency, 4.0));
#endif
#if CLOUD_OCTAVES >= 4
    weight3 = keepOrDrop(0.1664 * octaveFade(baseFrequency, 8.0));
#endif
#if CLOUD_OCTAVES >= 5
    weight4 = keepOrDrop(0.0915 * octaveFade(baseFrequency, 16.0));
#endif
#if CLOUD_OCTAVES >= 6
    weight5 = keepOrDrop(0.0503 * octaveFade(baseFrequency, 32.0));
#endif
    float weightSum = 1.0 + weight1 + weight2 + weight3 + weight4 + weight5;
    float weightSquares = 1.0 + weight1 * weight1 + weight2 * weight2
                        + weight3 * weight3 + weight4 * weight4 + weight5 * weight5;
    float contrast = clamp(CLOUD_REF_SPREAD * weightSum / (OCTAVE_SPREAD_FACTOR * sqrt(weightSquares)), 0.6, 1.6);

    io.weightsA = vec4(weight1, weight2, weight3, weight4);
    io.shapeTerms = vec4(weight5, 1.0 / weightSum, contrast, baseFrequency);

    vec2 slide = vec2(0.0);
    vec3 warpOffset = vec3(0.0);
#ifdef CLOUD_ANIMATED
    float spinAngle = SS_GameTime * Speed * 0.02;
    float morphClock = SS_GameTime * Speed * Morph;
    io.timeTerms = vec4(cos(spinAngle), sin(spinAngle), morphClock, mod(morphClock * MORPH_Z_RATE, 256.0));
    slide = vec2(morphClock * 0.07, morphClock * 0.04);
    // warp lookup = (field + slide) * 0.55 + warp drift, the field part is added per pixel
    warpOffset = vec3(slide, 0.0) * 0.55 + vec3(morphClock * 0.30, 0.0, morphClock * 0.10);
    io.warpOffset = warpOffset;
#endif
    io.driftTerms = vec4(slide, 1.0 / (1.0 + Wind * 3.0), 0.0);
#endif

    gl_Position = ProjMat * ModelViewMat * vec4(Position, 1.0);
}
