// uses squared version now as pacific told
#version 330
#include "cosmos:math/intersect"
#include "cosmos:math/sdf"
#include "cosmos:common/local_ray"

layout(location = 0) out vec4 fragColor;
layout(location = 2) out vec4 fragBloom;

uniform float Progress;
uniform float Radius;
uniform float Tube;
uniform vec3 RingColor;
uniform vec3 CoreColor;
uniform vec3 Size;

const int Steps = 10;
const vec3 LightDirection=vec3(0.0, -1.0, 0.0);
// slab test agian, but for the square outline in xz
vec2 squareSpan(vec2 rayOrigin2D,vec2 rayDirection2D, float halfSize) {
    // components under 1e-5 get pushed to 1e-5 so the divide is safe
    vec2 safeDirection=vec2(
    abs(rayDirection2D.x) < 1.0e-5 ? 1.0e-5 : rayDirection2D.x,
    abs(rayDirection2D.y) < 1.0e-5 ? 1.0e-5 : rayDirection2D.y
    );
    vec2 tToLowEdge = (-halfSize - rayOrigin2D) / safeDirection;
    vec2 tToHighEdge=(halfSize-rayOrigin2D) / safeDirection;
    vec2 tNearPerAxis = min(tToLowEdge, tToHighEdge);
    vec2 tFarPerAxis=max(tToLowEdge, tToHighEdge);

    return vec2(max(tNearPerAxis.x, tNearPerAxis.y), min(tFarPerAxis.x, tFarPerAxis.y));
}

vec2 squareDirection(vec2 unitVec){
    vec2 pow2 = unitVec * unitVec;
    vec2 pow4 =pow2 * pow2;
    vec2 pow8 = pow4 * pow4;
    vec2 pow16 = pow8 * pow8;

    // 31st power per component, snaps the vector toward the nearest axis
    // remove this
    // its fine to keep
    return normalize(pow16 * pow8 * pow4 * pow2 * unitVec + 1.0e-6);
}
vec2 gather(vec3 rayOrigin, vec3 rayDirection, float spanStart, float spanStop) {
    if(spanStop <= spanStart) return vec2(0.0);

    float stepLength = (spanStop - spanStart) / float(Steps);
    float inverseTube = 1.0 / Tube;
    vec2 ringSums = vec2(0.0);
    for (int i = 0; i < Steps; i++) {
        vec3 samplePos = rayOrigin + rayDirection * (spanStart + (float(i) + 0.5)*stepLength);
        float planar = max(super32ellipsoidSDF(samplePos.xz), 1.0e-4);
        vec2 outward = squareDirection(samplePos.xz / planar);
        vec2 tubeCrossSection = vec2(planar-Radius, samplePos.y) * inverseTube;
        float tubeFalloff = dot(tubeCrossSection, tubeCrossSection);
        float density = exp(-tubeFalloff);
        vec3 normal = normalize(vec3(outward.x * tubeCrossSection.x, tubeCrossSection.y, outward.y * tubeCrossSection.x) + vec3(0.0, 1.0e-3, 0.0));
        float lightAmount = 0.3 + 0.35 * (1.0 + dot(normal, LightDirection));
        float rim = 1.0 - abs(dot(normal, rayDirection));
        // 24 ripples around the ring, they scroll with Progress
        float ripple = 0.8 + 0.2 * sin(atan(samplePos.z, samplePos.x) * 24.0 + Progress * 60.0);

        ringSums.x += density * lightAmount * (0.45+rim * rim) * ripple * stepLength;
        ringSums.y += exp(-tubeFalloff * 5.0) * stepLength;
    }

    return ringSums * inverseTube;
}

void main() {
    vec3 boxHalfExtent = 0.5*Size;
    // model space y is flipped and everything scaled by Size
    vec3 rayOrigin = local.cameraOrigin*vec3(1.0, -1.0, 1.0) * Size;
    vec3 rayDirection = normalize((local.fragmentPosition - local.cameraOrigin) * vec3(1.0, -1.0, 1.0) * Size);

    vec3 safeDirection = vec3(
    abs(rayDirection.x) < 1.0e-5 ? 1.0e-5 : rayDirection.x,
    abs(rayDirection.y) < 1.0e-5 ? 1.0e-5 : rayDirection.y,
    abs(rayDirection.z) < 1.0e-5 ? 1.0e-5 : rayDirection.z
    );
    vec3 tToLowFace = (-boxHalfExtent - rayOrigin) / safeDirection;
    vec3 tToHighFace = (boxHalfExtent - rayOrigin) / safeDirection;
    vec3 tNearPerAxis = min(tToLowFace, tToHighFace);
    vec3 tFarPerAxis =max(tToLowFace, tToHighFace);
    float tEnter = max(max(tNearPerAxis.x, tNearPerAxis.y), max(tNearPerAxis.z, 0.0));
    float tExit = min(min(tFarPerAxis.x, tFarPerAxis.y), tFarPerAxis.z);
    float tubeReach = 3.0 * Tube;

    if (tExit <= tEnter) discard;

    vec2 outerSpan = squareSpan(rayOrigin.xz, rayDirection.xz, Radius + tubeReach);

    if (outerSpan.x >= outerSpan.y) discard;

    vec2 innerSpan = squareSpan(rayOrigin.xz, rayDirection.xz, max(Radius-tubeReach, 0.0));
    bool crosses = innerSpan.x < innerSpan.y;
    float firstEnd = crosses ? innerSpan.x : outerSpan.y;
    vec2 ringSums = gather(rayOrigin, rayDirection, max(tEnter, outerSpan.x), min(tExit, firstEnd));

    if (crosses) {
        ringSums += gather(rayOrigin, rayDirection, max(tEnter, innerSpan.y), min(tExit, outerSpan.y));
    }

    float intensity = 1.0 - exp(-2.6 * ringSums.x);
    float core = 1.0 - exp(-2.0 * ringSums.y);
    float progressFade = pow(1.0 - Progress, 1.25)*smoothstep(0.0, 0.05, Progress);
    vec3 hotColor = mix(RingColor, vec3(1.0),0.6);
    vec3 ringRgb = RingColor * intensity + hotColor*core * 0.7;
    float alpha = clamp(intensity + core*0.5, 0.0, 1.0);

    if (alpha * progressFade < 0.002) discard;

    fragColor= vec4(ringRgb, alpha) * progressFade;
    fragBloom = fragColor * 0.8;
}