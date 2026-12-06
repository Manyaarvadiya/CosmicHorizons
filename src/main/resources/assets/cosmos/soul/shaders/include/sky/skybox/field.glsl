#ifndef COSMOS_GALAXY_FIELD
#define COSMOS_GALAXY_FIELD

#include "cosmos:sky/skybox/noise"
#include "cosmos:sky/skybox/palette"

float calculateDensityField(vec3 galaxyPosition, float randomSeed) {
    // y is squashed 10x so this ends up a flat disc
    float falloffBase = max(1. - length(galaxyPosition * vec3(1.,10.,1.)), 0.);
    if(falloffBase == 0.) return 0.;
    float falloff = falloffBase * falloffBase;

    float voidBase=max(1. - length(galaxyPosition * vec3(1.3,17.,1.3)),0.);
    // outside the void one noise field is enough
    if (voidBase == 0.) {
        float primary=layeredNoiseField(galaxyPosition * 7., randomSeed) * 95. - 34.;
        return 2.7 * primary * falloff;
    }
    vec2 noisePair = layeredNoiseField2(galaxyPosition * 7., randomSeed);
    float primary = noisePair.x * 95. - 34.;
    float secondary = noisePair.y * 96. - 47.;
    float voidFalloff = voidBase * voidBase * voidBase;
    float blend = clamp(secondary * voidFalloff, 0., 1.);
    // mix toward -2.7 where the void kicks in
    return mix(2.7 * primary * falloff, -2.7, blend);
}

vec3 evaluateGalaxyField(vec3 galaxyPosition, vec3 coreColor, vec3 middleColor, vec3 edgeColor) {
    return calculateDensityField(galaxyPosition, Seed) * calculateColorGradient(galaxyPosition, coreColor, middleColor, edgeColor);
}

#endif