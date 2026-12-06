#ifndef COSMOS_CLOUD_VARYING
#define COSMOS_CLOUD_VARYING

#ifndef LOD_LEVEL
#define LOD_LEVEL 1
#endif

#include "cosmos:universe/planet/cloud/params"

// octaves per tier. weights fall by 0.55 per octave (the old ones by 0.5) so the middle sizes keep more
// of the energy, that is what makes the clouds look busier. CLOUD_REF_SPREAD is the spread the old fbm of
// that tier had, the shader rescales to it so Density still means about the same coverage
#if LOD_LEVEL >= 5
#define CLOUD_OCTAVES 2
#define CLOUD_REF_SPREAD 0.132
#elif LOD_LEVEL >= 3
#define CLOUD_OCTAVES 3
#define CLOUD_REF_SPREAD 0.120
#else
#define CLOUD_OCTAVES 6
#define CLOUD_REF_SPREAD 0.1143
#define CLOUD_ANIMATED
#endif

#ifdef STAGE_VERTEX
out CloudVarying {
#else
in CloudVarying {
#endif
    vec3 normal;
    vec3 localpos;
    // everything below is the same on every vertex (it only depends on Size / time), so it is worked out
    // 4 or so times per frame in the vertex stage and not once per pixel. not flat on purpose, identical
    // values interpolate to themselves and it dodges driver quirks
    // weights of octave 1..4 (octave 0 is always 1)
    vec4 weightsA;
    // x = weight of octave 5, y = 1 / sum of weights, z = contrast, w = lattice cells per unit of the first octave
    vec4 shapeTerms;
    // x / y = slow slide of the whole field, z = 1 / wind stretch of x
    vec4 driftTerms;
#ifdef CLOUD_ANIMATED
    // x = cos of the spin, y = sin of the spin, z = morph clock, w = morph clock wrapped for the lattice z axis
    vec4 timeTerms;
    // where the warp lookup starts, slide and warp drift already added up
    vec3 warpOffset;
#endif
} io;


#endif
