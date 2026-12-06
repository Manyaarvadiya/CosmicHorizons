#version 330 core
#include "cosmos:lighting/wrap_diffuse"
#include "cosmos:universe/planet/surface/lod/varying"
#ifdef NEEDS_PER_FRAGMENT_LIGHT
#include "cosmos:universe/planet/surface/normal_map"
#endif

#if LOD_LEVEL == 2 && defined(MATERIAL_GAS) && !defined(NEEDS_PER_FRAGMENT_LIGHT)
#define FLOW
#include "cosmos:universe/planet/surface/flow"
#endif

#if LOD_LEVEL <= 4
#include "cosmos:common/targets"
#include "cosmos:universe/planet/surface/material"
#else
layout(location=0) out vec4 fragColor;
#endif

uniform sampler2D AlbedoMap;
uniform vec3 LightDir;
uniform vec3 LightColor;
uniform float AmbientStrength;

#if LOD_LEVEL <= 4
uniform sampler2D NightMap;

#if LOD_LEVEL == 3
const float BloomDayScale=0.6;
#else
const float BloomDayScale = 0.42;
#endif
#endif

#if LOD_LEVEL <= 3
uniform sampler2D EmissiveMap;
#endif

#ifdef NEEDS_PER_FRAGMENT_LIGHT
uniform sampler2D NormalMap;
#endif

#ifdef FLOW
uniform sampler2D FlowMap;
const float FlowIntensity = 0.28;
#endif
void main() {
    #ifdef FLOW
    vec4 baseColor = flowedAlbedo(AlbedoMap, FlowMap, io.uv, texture(AlbedoMap, io.uv), 1.0, FlowIntensity);
    #else
    vec4 baseColor = texture(AlbedoMap, io.uv);
    #endif

    #ifdef NEEDS_PER_FRAGMENT_LIGHT
    vec3 shadeNormal = perturbNormal(NormalMap, io.uv, io.normal, io.tangent, io.bitangent);
    #else
    vec3 shadeNormal = normalize(io.normal);
    #endif

    // same terms as surface.fsh, every lod goes trough this so the dark side is the same on all of them
    float lightDot = dot(shadeNormal, LightDir);
    float diffuse = wrapDiffuse(lightDot, LOD_WRAP);
    vec3 light = LightColor * (AmbientStrength + diffuse);

    #if LOD_LEVEL == 5
    fragColor = vec4(baseColor.rgb * light, baseColor.a);
    #else
    if (baseColor.a < 0.01) discard;

    vec3 litColor = baseColor.rgb * light;

    vec4 bloomOut = vec4(0.0, 0.0, 0.0, 1.0);

    if ((Mat.Night || Bloom.Night) && lightDot < 0.0) {
        float nigthAmt = clamp(-lightDot, 0.0, 1.0);
        vec4 nightTex = texture(NightMap, io.uv);
        float nightBlend = nightTex.a * nigthAmt;
        if (Mat.Night) litColor = mix(litColor, nightTex.rgb, nightBlend);
        if(Bloom.Night) bloomOut += vec4(nightTex.rgb * nigthAmt,nightBlend);
    }

    if (Bloom.Day) bloomOut += vec4(baseColor.rgb * LightColor * (diffuse*Bloom.Strength * BloomDayScale), diffuse);

    fragColor = vec4(litColor, baseColor.a);

    #if LOD_LEVEL <= 3
    if (Mat.Emissive) {
        vec4 glowTex = texture(EmissiveMap, io.uv);
        fragColor += glowTex;
        bloomOut += glowTex;
    }
    #endif


    fragBloom = bloomOut;
    #endif
}
