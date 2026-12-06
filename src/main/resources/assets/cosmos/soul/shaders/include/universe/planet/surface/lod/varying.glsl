#ifndef COSMOS_SURFACE_LOD_VARYING
#define COSMOS_SURFACE_LOD_VARYING

#ifndef LOD_LEVEL
#define LOD_LEVEL 2
#endif

#if LOD_LEVEL == 2 && defined(MATERIAL_NORMAL)
#define NEEDS_PER_FRAGMENT_LIGHT
#endif

// same wrap as the full surface shader
const float LOD_WRAP = SURFACE_WRAP;
const float LOD_AMBIENT = 0.04;

#ifdef STAGE_VERTEX
out LodVarying {
#else
in LodVarying {
#endif
    vec2 uv;
    vec3 normal;
#ifdef NEEDS_PER_FRAGMENT_LIGHT
    vec3 tangent;
    vec3 bitangent;
#endif
} io;

#endif