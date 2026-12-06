#ifndef COSMOS_GALAXY_PALETTE
#define COSMOS_GALAXY_PALETTE
#include "cosmos:sky/skybox/noise"

vec3 calculateColorGradient(vec3 galaxyPosition, vec3 coreColor, vec3 middleColor,vec3 edgeColor) {
    float distanceFromCenter = length(galaxyPosition);
    float innerBlend = clamp(distanceFromCenter * 3. - 0.3, 0., 1.);
    float outerBlend = clamp(distanceFromCenter * 3. - 0.75, 0., 1.);
    return mix(coreColor, mix(middleColor, edgeColor, outerBlend), innerBlend);
}

vec3 normalizeColor(vec3 paletteColor) {
    float maxComponent = max(abs(paletteColor.x), max(abs(paletteColor.y), abs(paletteColor.z)));
    return paletteColor / maxComponent;
}


vec3 generateColorPalette(float randomSeed, float paletteIndex) {
    return vec3(pseudoRandom(randomSeed,paletteIndex, 0.), pseudoRandom(randomSeed, paletteIndex, 1.), pseudoRandom(randomSeed, paletteIndex, 2.));
}

#endif