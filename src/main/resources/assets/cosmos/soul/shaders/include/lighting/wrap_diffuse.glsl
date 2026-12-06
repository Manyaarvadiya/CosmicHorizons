#ifndef COSMOS_LIGHTING_WRAP_DIFFUSE
#define COSMOS_LIGHTING_WRAP_DIFFUSE

// one wrap for everything lit by the sun (surface, lods, clouds, atmosphere mask), keep them the same or the terminator moves between lods
const float SURFACE_WRAP = 0.1454823;

float wrapDiffuse(float normalDotLight, float wrapAmount){
    return max((normalDotLight + wrapAmount) * (1.0 / (1.0 + wrapAmount)), 0.0);
}

#endif