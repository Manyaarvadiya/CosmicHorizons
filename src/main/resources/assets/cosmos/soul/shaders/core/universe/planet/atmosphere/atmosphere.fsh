// got rid of sky mrt to use additive blending like jamiscus told
#version 330 core
#include "cosmos:common/targets"
#include "cosmos:lighting/wrap_diffuse"
#include "cosmos:common/local_ray"
#include "cosmos:math/intersect"

uniform float Radius;
uniform float Thickness;
uniform vec3 WaveLength;
uniform float Falloff;
uniform float Scatter;

const float LOG2E = 1.442695;
const float STRIDE_SCALE = 0.9999 / 5.0;
// sun mask goes off the angle to the sun, from the wrapped terminator of the surface up to MASK_FULL
// it used the raw position before so it moved with the shell height and with the lod steps
const float MASK_FULL = 0.15;
const float MASK_INV = 1.0 / (MASK_FULL + SURFACE_WRAP);

#ifndef LOD_LEVEL
#define LOD_LEVEL 1
#endif

#if LOD_LEVEL >= 5
#define ATM_STEPS 2
#elif LOD_LEVEL >= 3
#define ATM_STEPS 3
#else
#define ATM_STEPS 6
#endif

// each step stands in for ATM_GROUP of the 6 base steps
const float ATM_GROUP = 6.0 / float(ATM_STEPS);
const float ATM_OFFSET = (ATM_GROUP - 1.0) * 0.5;
const float ATM_EXT = (ATM_GROUP + 1.0) / (2.0 * ATM_GROUP);

void main() {
    fragBloom = vec4(0.0);

    vec3 rayOrigin =local.cameraOrigin;
    vec3 rayDirection = normalize(local.fragmentPosition - rayOrigin);
    vec3 sunDirection=local.sunDirection;

    vec2 outerHit =sizedBoxIntersect(rayOrigin, rayDirection, 0.5);
    if(outerHit.x < 0.0) discard;

    float innerHalf = Radius / (Radius + Thickness) * 0.5;
    float innerHitT = sizedBoxIntersect(rayOrigin, rayDirection, innerHalf).x;
    if(innerHitT < 0.0) innerHitT = 999.0;

    float spanLength = min(outerHit.y,innerHitT) - outerHit.x;
    if (spanLength <= 0.0) { discard; }
    // 5 strides across the span, the scale sits a hair under 1/5
    float stepLength = spanLength * STRIDE_SCALE;


    vec3 marchPosition = rayOrigin + rayDirection * outerHit.x;
    vec3 stepVec = rayDirection * stepLength;

    float invRange = 1.0 / (0.5 - innerHalf);
    float falloffK = Falloff * invRange * LOG2E;

    // (400 / wavelength)^4 per channel
    vec3 waveRatio=400.0 / WaveLength;
    vec3 waveRatioSq = waveRatio*waveRatio;
    vec3 scatterCoeffs = waveRatioSq * waveRatioSq * Scatter;
    vec3 scatterCoeffsLog = scatterCoeffs * LOG2E;

    vec3 radiance=vec3(0.0);
    float extinction = 0.0;

    vec3 groupStep=stepVec * ATM_GROUP;
    float weight = stepLength * ATM_GROUP;
    marchPosition += stepVec * ATM_OFFSET;
    for (int i=0; i < ATM_STEPS; i++) {
        float shellDist = shellMetric(marchPosition, innerHalf) - innerHalf;
        float layerDensity = exp2(-shellDist * falloffK) * (1.0 - shellDist * invRange) * weight;

        float maskT = clamp((dot(sunDirection, normalize(marchPosition)) + SURFACE_WRAP) * MASK_INV, 0.0, 1.0);
        // smoothstep written out
        float mask = maskT * maskT * (3.0 - 2.0 * maskT);
        radiance += layerDensity * mask * exp2(-(extinction + layerDensity * ATM_EXT) * scatterCoeffsLog);
        extinction += layerDensity;

        marchPosition += groupStep;
    }

    radiance *= scatterCoeffs * 1.6;

    float maxChan=max(radiance.x, max(radiance.y, radiance.z));
    if (maxChan <= 0.0) discard;

    fragColor = vec4(radiance / maxChan, 1.0 - exp(-maxChan));
}