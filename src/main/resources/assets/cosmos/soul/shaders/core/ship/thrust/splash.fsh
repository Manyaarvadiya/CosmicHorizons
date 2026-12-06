#version 330
#include "cosmos:math/intersect"
#include "cosmos:ship/thrust/hash"
#include "cosmos:ship/thrust/noise"
#include "cosmos:common/local_ray"

layout(location=0) out vec4 fragColor;
layout(location = 2) out vec4 fragBloom;

uniform float Strength;
uniform float Brightness;
uniform float Radius;
uniform float Height;
uniform vec3 Skew;
uniform vec3 ReachA;
uniform vec3 ReachB;
uniform vec3 ReachC;
uniform vec3 CoreColor;
uniform vec3 PlumeColor;
uniform vec3 ShockColor;
uniform vec3 Size;

uniform float SS_GameTime;

const int Steps = 14;
const float TwoPi = 6.2831853;

float sectorReach(float angle) {
    float reach[8] = float[8](ReachA.x, ReachA.y,ReachA.z, ReachB.x, ReachB.y, ReachB.z, ReachC.x, ReachC.y);
    float sectorPosition = fract(angle / TwoPi) * 8.0;
    int sectorA = int(floor(sectorPosition));
    int sectorB = (sectorA+1) % 8;
    float sectorBlend = fract(sectorPosition);
    // smoothstep written out
    sectorBlend = sectorBlend * sectorBlend * (3.0 - 2.0*sectorBlend);
    return mix(reach[sectorA], reach[sectorB], sectorBlend);
}

void main() {
    if (Strength <= 0.002) { discard; }

    vec3 boxHalfExtent = 0.5 * Size;
    vec3 rayOrigin = local.cameraOrigin*vec3(1.0, -1.0, 1.0)*Size;
    vec3 rayDirection = normalize((local.fragmentPosition - local.cameraOrigin) * vec3(1.0, -1.0, 1.0)*Size);

    // components under 1e-5 get pushed to 1e-5 so the divide is safe
    vec3 safeDirection=vec3(
        abs(rayDirection.x) < 1.0e-5 ? 1.0e-5 : rayDirection.x,
        abs(rayDirection.y) < 1.0e-5 ? 1.0e-5 : rayDirection.y,
        abs(rayDirection.z) < 1.0e-5 ? 1.0e-5 : rayDirection.z
    );
    vec3 tToLowFace = (-boxHalfExtent-rayOrigin) / safeDirection;
    vec3 tToHighFace = (boxHalfExtent - rayOrigin) / safeDirection;
    vec3 tNearPerAxis = min(tToLowFace, tToHighFace);
    vec3 tFarPerAxis = max(tToLowFace,tToHighFace);
    float tEnter = max(max(tNearPerAxis.x, tNearPerAxis.y), max(tNearPerAxis.z, 0.0));
    float tExit = min(min(tFarPerAxis.x, tFarPerAxis.y), tFarPerAxis.z);

    if (tExit <= tEnter) discard;

    vec2 skew = Skew.xy;
    float skewLength = length(skew);
    vec2 skewAxis = skewLength > 1.0e-4 ? skew / skewLength : vec2(1.0, 0.0);
    // time wraps at 1000
    float wrappedTime = mod(SS_GameTime, 1000.0);
    float stepLength=(tExit-tEnter) / float(Steps);

    float densityWeight = 0.0;
    float coreHeat = 0.0;
    vec3 tintSum = vec3(0.0);

    for(int i = 0; i < Steps; i++) {
        vec3 samplePos = rayOrigin + rayDirection * (tEnter + (float(i) + 0.5) * stepLength);
        vec2 planePosition = samplePos.xz;
        float heightAboveBase = samplePos.y+boxHalfExtent.y;
        float reachDistance = max(length(planePosition), 1.0e-4);

        float along = dot(planePosition, skewAxis);
        float across = dot(planePosition, vec2(-skewAxis.y, skewAxis.x));
        // plane is stretched on the skew side and squeezed a bit on the other
        float skewStretch = along > 0.0 ? 1.0 + skewLength : 1.0 - 0.45 * skewLength;
        float skewedDistance = length(vec2(along / skewStretch, across));
        float angle = atan(planePosition.y, planePosition.x);
        float sectorLimit = max(sectorReach(angle), 0.2);
        float nominalReach=Radius * reachDistance / max(skewedDistance, 1.0e-4);
        // thicker where the sector reach is shorter than the plain radius, capped at 2.5
        float squeeze = clamp(nominalReach / sectorLimit, 1.0, 2.5);
        float radial = max(skewedDistance / Radius, reachDistance / sectorLimit);

        float fadeOut = 1.0 - smoothstep(0.3, 1.0,radial);
        float thickness = max(Height * mix(1.0, 0.3, smoothstep(0.0, 0.9, radial)) * squeeze, 0.05);
        float heightRatio = heightAboveBase / thickness;
        float body=exp(-heightRatio * heightRatio * 2.0) * (1.0 - smoothstep(0.7, 1.0, heightAboveBase / Size.y));

        float streakNoise = valueNoise(vec2(angle * 5.0 + 20.0, radial * 7.0-wrappedTime * 0.6));
        float ripple = 0.7 + 0.3*streakNoise;
        float ringOffset =(radial - 0.26) / 0.09;
        float ring = exp(-ringOffset*ringOffset);
        float core = exp(-radial * radial * 14.0);

        float density=fadeOut * body * ripple * (0.55 + 0.9 * core + 0.6 * ring);

        densityWeight += density * stepLength;
        coreHeat += core * body * fadeOut*stepLength;
        tintSum += mix(PlumeColor, ShockColor, clamp(ring * 0.8 + core * 0.4, 0.0,1.0)) * density * stepLength;
    }

    if (densityWeight <= 1.0e-5) discard;

    float intensity = 1.0 - exp(-3.4 * densityWeight);
    float glow=1.0 - exp(-2.4 * coreHeat);
    vec3 averageTint = tintSum / densityWeight;
    vec3 colour = mix(averageTint,mix(CoreColor, vec3(1.0), 0.55), glow * 0.7) * 1.15;
    float alpha = clamp(intensity + glow*0.35, 0.0, 1.0) * Strength;

    if (alpha < 0.002) discard;

    fragColor = vec4(colour, alpha)*Brightness;
    fragBloom=fragColor * 0.8;
}
