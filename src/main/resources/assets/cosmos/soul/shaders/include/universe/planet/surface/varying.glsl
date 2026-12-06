#ifndef COSMOS_SURFACE_VARYING
#define COSMOS_SURFACE_VARYING

#ifdef STAGE_VERTEX
out SurfaceVarying {
#else
in SurfaceVarying {
#endif
    vec3 fragpos;
    vec3 normal;
    vec2 uv;
#ifdef MATERIAL_NORMAL
    vec3 tangent;
    vec3 bitangent;
#endif
} io;

#endif