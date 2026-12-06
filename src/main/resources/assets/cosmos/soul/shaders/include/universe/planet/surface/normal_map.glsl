#ifndef COSMOS_SURFACE_NORMAL_MAP
#define COSMOS_SURFACE_NORMAL_MAP

vec3 perturbNormal(sampler2D normalMap, vec2 uv, vec3 normal, vec3 tangent, vec3 bitangent) {
    vec3 rawNormalSample = texture(normalMap, uv).rgb;
    mat3 tangentToWorld = mat3(tangent, bitangent, normal);
    return normalize(tangentToWorld * (rawNormalSample * 2.0 - 1.0));
}

#endif