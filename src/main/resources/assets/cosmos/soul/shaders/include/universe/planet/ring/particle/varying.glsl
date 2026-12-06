#ifndef COSMOS_RING_PARTICLE_VARYING
#define COSMOS_RING_PARTICLE_VARYING

#ifdef STAGE_VERTEX
out ParticleVarying {
#else
in ParticleVarying {
#endif
    vec3 fragpos;
    vec2 corner;
    flat vec3 center;
    flat vec3 invX;
    flat vec3 invY;
    flat vec3 invZ;
    flat vec3 tint;
    flat float shadow;
    flat float uvScale;
    flat float detail;
    // which face of the atlas a textured billboard shows, from the instance id so it does not change with the view
    flat float faceTile;
    // colour of the flat (small) particles, worked out once per instance in the vertex shader instead of once per pixel
    flat vec3 flatColor;
    // where the light comes from across the flat quad (quad plane, -1..1), so a flat particle has a lit and a dark side like the cubes
    flat vec2 flatLightDir;
} io;
#endif
