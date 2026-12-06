#ifndef COSMOS_RING_FLAT_VARYING
#define COSMOS_RING_FLAT_VARYING

#ifdef STAGE_VERTEX
out RingVarying {
#else
in RingVarying {
#endif
    vec2 uv;
    flat vec3 normal;
    vec3 fragpos;
    float depth;
} io;

#endif