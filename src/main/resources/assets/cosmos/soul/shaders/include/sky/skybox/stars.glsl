#ifndef COSMOS_GALAXY_STARS
#define COSMOS_GALAXY_STARS

#include "cosmos:sky/skybox/noise"

// tresholded noise, only the high peaks survive
float generateStarField(vec3 viewDirection,float scale, float seedShift, float power) {
    float noiseValue = sampleNoiseField(viewDirection*scale, Seed + seedShift);
    return clamp(pow(noiseValue, power) * 4. - 2., 0., 1.) * 0.5;
}

#endif
