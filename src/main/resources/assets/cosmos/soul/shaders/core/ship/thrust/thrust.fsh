#version 330
#ifdef GL_ARB_conservative_depth
#extension GL_ARB_conservative_depth : enable
#endif
#include "cosmos:math/intersect"
#include "cosmos:ship/thrust/plume"
#include "cosmos:ship/thrust/hash"
#include "cosmos:ship/thrust/noise"
#include "cosmos:common/local_ray"

#ifdef GL_ARB_conservative_depth
layout (depth_less) out float gl_FragDepth;
#endif

layout(location = 0) out vec4 fragColor;
layout(location = 2) out vec4 fragBloom;

uniform float Power;
uniform float Brightness;
uniform vec3 CoreColor;
uniform vec3 PlumeColor;
uniform vec3 ShockColor;
uniform vec3 Bend;
uniform vec3 Shrink;
uniform float Fit;
uniform float Top;
uniform float Widen;
uniform float Contact;
uniform float Cushion;
uniform float Stagnate;
uniform vec3 SurfaceNormal;
uniform vec3 SurfacePoint;

uniform float SS_GameTime;
uniform mat4 ModelViewMat;
uniform mat4 ProjMat;

float nearestEntry=1.0e9;

#ifdef ION
const float Multiplier = 1.4;
#else
const float Multiplier = 1.0;
#endif

#if defined(RAPTOR) || defined(HAWK)
vec4 expansionPlumeLayer(vec3 boxNormalizedPoint, float radial) {
    #if defined(RAPTOR)
    float biasedY = boxNormalizedPoint.y * 0.49 + 0.51;
    float alongT = boxNormalizedPoint.y * 0.5 + 0.5;
    float taper=max(mix(1.0, 0.0, alongT / 3), 0.01);

    float density = clamp((1.0 - length(vec2(radial / taper,biasedY))) / biasedY, 0.0, 1.0);
    vec3 layerColor = mix(PlumeColor, CoreColor, (boxNormalizedPoint.y + 1.0) * 1.1)*(1.0 - boxNormalizedPoint.y*0.9);
    return vec4(layerColor, density)*1.2;
    #else
    float axial=abs(boxNormalizedPoint.y * 0.5 + 0.7);
    float density = (1.0-clamp(length(vec2(radial, axial)), 0.0, 1.0)) * (0.5 - 0.5 * boxNormalizedPoint.y) * 1.7;
    vec3 layerColor = mix(PlumeColor, CoreColor, (boxNormalizedPoint.y + 1.0) * 1.4) * (1.0 - boxNormalizedPoint.y * 0.9)*0.3;
    return vec4(layerColor, density)*3.4;
    #endif
}
#else
vec4 expansionPlumeLayer(vec3 boxNormalizedPoint, float radial) {
    #if defined(FRONTIER)
    boxNormalizedPoint.xz *= (1.0 + (boxNormalizedPoint.y + 1.0) * (boxNormalizedPoint.y + 1.0)*0.3);
    float biasedY = boxNormalizedPoint.y * 0.49 + 0.51;
    float density=clamp((1.0 - length(vec2(radial, biasedY))) / biasedY,0.0, 1.0);
    vec3 layerColor = mix(PlumeColor, CoreColor, (boxNormalizedPoint.y + 1.0) * 1.1) * (1.0 - boxNormalizedPoint.y * 0.9);
    return vec4(layerColor, density)*0.7;
    #else
    float biasedY = boxNormalizedPoint.y * 0.49 + 0.51;
    float density = clamp((1.0 - length(vec2(radial, sqrt(biasedY)))) / biasedY, 0.0, 1.0);
    return vec4(mix(CoreColor, PlumeColor, boxNormalizedPoint.y*0.5 + 0.5) * (1.0 - boxNormalizedPoint.y * 0.9), density)*0.85;
    #endif
}
#endif

vec4 shockLayer(vec3 boxNormalizedPoint, float radial, float layerStrength) {
    #if defined(RAPTOR)
    float yFromDisk = boxNormalizedPoint.y + 0.4;
    float absoluteY = abs(yFromDisk);
    float pinched = yFromDisk + (1.0 - absoluteY) * 0.82;
    float density = clamp(1.0 - length(vec2(radial, sqrt(abs(pinched)))), 0.0, 1.0);
    return vec4(ShockColor, 2.0) * (density * layerStrength);
    #elif defined(HAWK)
    float yFromDisk = boxNormalizedPoint.y;
    float density = clamp(1.0 - length(vec2(radial, yFromDisk*0.5 + 0.5)), 0.0, 1.0);
    return vec4(ShockColor, 2.0) * (density * layerStrength * (Power*0.7 + 0.3)) * 0.2;
    #else
    float density = barrelShockDensity(radial, boxNormalizedPoint.y + 0.4);
    return vec4(ShockColor, 1.0) * (density * layerStrength);
    #endif
}

const float BendCurve=2.0;
const float PowerFadeIn=0.12;

vec3 plumeOffset(float localHeight) {
    float fromNozzle = clamp(localHeight + 0.5, 0.0, 1.0);
    return vec3(Bend.x,0.0, Bend.z)*pow(fromNozzle, BendCurve);
}

void marchLayer(inout vec4 accumulatedLight, Ray ray, AABB layerBox, int layerStepCount, int layerIndex) {
    AABB shapedBox=layerBox;
    shapedBox.min.xz *= Shrink.xz;
    shapedBox.max.xz *= Shrink.xz;

    AABB reachBox = shapedBox;
    reachBox.min.xz *= Widen;
    reachBox.max.xz *= Widen;
    reachBox.max.y = min(reachBox.max.y, Top);
    reachBox.min.xz += min(Bend.xz, vec2(0.0));
    reachBox.max.xz += max(Bend.xz, vec2(0.0));

    vec2 widthStretch = (reachBox.max.xz - reachBox.min.xz) / max(shapedBox.max.xz - shapedBox.min.xz,vec2(0.0001));
    // more steps when the widened box is wider than the shaped one, capped at 3x
    layerStepCount = min(int(float(layerStepCount) * max(widthStretch.x, widthStretch.y)),layerStepCount*3);

    vec4 marchInfo = marchSetup(ray, reachBox, layerStepCount);
    if (marchInfo.w == 0.0) return;
    nearestEntry = min(nearestEntry, marchInfo.x);

    float invSteps = 1.0 / float(layerStepCount);
    vec3 entryPos = rayAt(ray, marchInfo.x);
    vec3 exitPos = rayAt(ray,marchInfo.y);

    for (int i = 0; i <= layerStepCount; i++) {
        vec3 samplePos = mix(entryPos, exitPos,float(i)*invSteps);
        // with Contact on, samples under the surface plane are skipped
        float distanceAboveSurface = Contact > 0.0 ? dot(SurfaceNormal, samplePos - SurfacePoint) : 1000.0;
        if(distanceAboveSurface <= 0.0) continue;

        float contactSqueeze = Contact * pow(1.0 - smoothstep(0.0, Cushion, distanceAboveSurface), 2.0);
        vec3 boxNormalizedPoint = boxNormal(samplePos-plumeOffset(samplePos.y), shapedBox);
        boxNormalizedPoint.xz /= 1.0 + Stagnate * contactSqueeze;
        float radial = super8ellipsoidSDF(boxNormalizedPoint.xz);
        vec4 layerHit= (layerIndex == 0) ? expansionPlumeLayer(boxNormalizedPoint, radial)
            #if defined(RAPTOR) || defined(FRONTIER)
            : (layerIndex == 1) ? shockLayer(boxNormalizedPoint, radial, 30.0 * Power*0.7 + 0.3)
            : shockLayer(boxNormalizedPoint, radial, 7.0);
            #elif defined(HAWK)
            : (layerIndex == 1) ? shockLayer(boxNormalizedPoint, radial, 10.0)
            : shockLayer(boxNormalizedPoint,radial, 3.0);
            #else
            : (layerIndex == 1) ? shockLayer(boxNormalizedPoint, radial, 30.0 * Power * Multiplier * 0.7 + 0.3)
            : shockLayer(boxNormalizedPoint, radial, 7.0);
            #endif
        accumulatedLight += layerHit * (1.0 + 0.4 * contactSqueeze) * marchInfo.z;
    }
}

// depth of the nearest plume entry, undoing Fit and the y flip, falls back to the fragment depth
float entryDepth(Ray ray) {
    if (nearestEntry > 1.0e8) return gl_FragCoord.z;


    vec3 nearestEntryPoint= rayAt(ray, nearestEntry);
    nearestEntryPoint.y = -0.5 + (nearestEntryPoint.y + 0.5) / max(Fit, 0.0001);
    nearestEntryPoint.y = -nearestEntryPoint.y;
    vec4 entryClip=ProjMat * ModelViewMat * vec4(nearestEntryPoint,1.0);
    if(entryClip.w <= 0.0001) { return 0.0; }

    return clamp(entryClip.z / entryClip.w*0.5 + 0.5, 0.0, gl_FragCoord.z);
}

void main() {
    if (Power <= 0.001) discard;

    vec3 localEyePosition = local.cameraOrigin*vec3(1.0, -1.0,1.0);
    vec3 rawRayDirection = (local.fragmentPosition-local.cameraOrigin) * vec3(1.0, -1.0, 1.0);
    localEyePosition.y = -0.5 + (localEyePosition.y + 0.5) * Fit;
    rawRayDirection.y *= Fit;

    Ray ray;
    ray.origin = localEyePosition;
    ray.direction = normalize(rawRayDirection);
    float hashState = mod(SS_GameTime, 1000.0);

    #if defined(HAWK) || defined(FRONTIER)

    vec3 noiseSampleDirection = normalize(local.fragmentPosition-normalize(local.cameraOrigin) * 2.0);
    vec2 noiseUV = vec2(atan(noiseSampleDirection.x, noiseSampleDirection.z), noiseSampleDirection.y);
    #if defined(HAWK)
    float noiseWobble = valueNoise(noiseUV * vec2(4.0, 12.0) + vec2(0.0, fract(SS_GameTime / 800.0) * 1000.0)) - 0.5;

    vec2 swirlOffset = normalize(ray.origin.zx) * vec2(1.0, -1.0) * (noiseWobble * 0.2);
    #else
    float noiseWobble = valueNoise(noiseUV*vec2(19.0, 23.0) + vec2(0.0, fract(SS_GameTime / 800.0) * 1000.0))
        * 2.3 * (1.0 - noiseUV.y * noiseUV.y);
    #endif
    #elif defined(ION)
    float animTime=mod(SS_GameTime, 1000.0);
    hashState = animTime;
    vec3 viewDirection = normalize(local.fragmentPosition - normalize(local.cameraOrigin));
    float horizontalLength = length(viewDirection.xz);
    vec2 sphericalUV = vec2(atan(viewDirection.x, viewDirection.z), atan(horizontalLength, viewDirection.y));
    float plumeTurbulence = valueNoise(sphericalUV * vec2(15.0, 7.0) - vec2(0.0,animTime)) * Multiplier;
    #endif

    fragColor = vec4(0.0);

    #if defined(RAPTOR)

    AABB plumeBox;
    plumeBox.min = vec3(-0.3, -0.5, -0.3);
    plumeBox.max = vec3(0.3, 0.4, 0.3);
    plumeBox.max.y = mix(-0.25, plumeBox.max.y + consumeHash(hashState) * 0.1, Power);
    marchLayer(fragColor, ray,plumeBox, 4, 0);

    AABB barrelBox;
    barrelBox.min=vec3(-0.17, -0.45, -0.17);
    barrelBox.max = vec3(0.17, 0.34, 0.17);
    barrelBox.max.y = mix(-0.15, barrelBox.max.y+consumeHash(hashState) * 0.1, Power);
    marchLayer(fragColor, ray, barrelBox, 3, 2);

    fragBloom = fragColor / 1.78;

    #elif defined(HAWK)

    AABB plumeBox;
    plumeBox.min = vec3(-0.5, -0.5, -0.5);
    plumeBox.max = vec3(0.5, 0.8, 0.5);
    plumeBox.max.y = mix(-0.25, plumeBox.max.y, Power);
    {

        vec2 plumeBoxHit = rayBoxIntersect(ray, plumeBox);
        float heightFrac = (rayAt(ray, plumeBoxHit.x).y+0.5)*3.0;
        vec2 swirlAtHeight = swirlOffset * heightFrac;
        plumeBox.min.xz = (plumeBox.min.xz+swirlAtHeight) * 0.75;
        plumeBox.max.xz = (plumeBox.max.xz + swirlAtHeight) * 0.75;
    }
    marchLayer(fragColor, ray, plumeBox, 6, 0);
    AABB machBox;
    machBox.min= vec3(-0.16, -0.5, -0.16);
    machBox.max=vec3(0.16,-0.15, 0.16);
    machBox.max.y += consumeHash(hashState) * 0.03;
    marchLayer(fragColor, ray, machBox, 6, 1);

    AABB barrelBox;
    barrelBox.min=vec3(-0.2, -0.5, -0.2);
    barrelBox.max = vec3(0.2, 0.1,0.2);
    barrelBox.max.y += consumeHash(hashState) * 0.03;
    marchLayer(fragColor, ray, barrelBox, 2, 2);

    fragBloom=fragColor / 1.9;

    #elif defined(FRONTIER)

    AABB plumeBox;
    plumeBox.min = vec3(-0.3, -0.5, -0.3);
    plumeBox.max = vec3(0.3, 0.4, 0.3);
    plumeBox.max.y += (consumeHash(hashState) + noiseWobble * 2.0) * 0.1;
    plumeBox.max.y = mix(-0.25, plumeBox.max.y, Power);
    marchLayer(fragColor, ray, plumeBox, 4, 0);

    AABB machBox;
    machBox.min = vec3(-0.09, -0.5, -0.09);
    machBox.max = vec3(0.09, -0.21, 0.09);
    machBox.max.y += (consumeHash(hashState) + noiseWobble)*0.03;
    marchLayer(fragColor, ray, machBox, 3, 1);

    AABB barrelBox;
    barrelBox.min = vec3(-0.17, -0.5, -0.17);
    barrelBox.max = vec3(0.17, -0.06, 0.17);
    barrelBox.max.y += (consumeHash(hashState)+noiseWobble) * 0.05;
    marchLayer(fragColor, ray, barrelBox, 3, 2);

    fragBloom = fragColor / 1.767;

    #else

    float firstHash = consumeHash(hashState);
    float hashAndTurb = consumeHash(hashState) + plumeTurbulence;

    AABB plumeBox;
    plumeBox.min = vec3(-0.3, -0.5, -0.3);
    plumeBox.max =vec3(0.3, 0.5, 0.3);
    plumeBox.max.y = min(mix(-0.25, plumeBox.max.y - (firstHash + plumeTurbulence) * 0.1, Power * Multiplier), 0.5);
    marchLayer(fragColor, ray, plumeBox, 10, 0);

    AABB machBox;
    machBox.min = vec3(-0.07, -0.5, -0.07);
    machBox.max=vec3(0.07, -0.28,0.07);
    machBox.max.y += hashAndTurb*0.03;
    marchLayer(fragColor, ray, machBox, 4, 1);

    AABB barrelBox;
    barrelBox.min = vec3(-0.14, -0.5, -0.14);
    barrelBox.max = vec3(0.14, -0.15, 0.14);
    barrelBox.max.y += hashAndTurb * 0.05;
    marchLayer(fragColor, ray, barrelBox, 5, 2);

    fragBloom = fragColor / 2.1;

    #endif

    float powerFade = smoothstep(0.0, PowerFadeIn, Power);
    fragColor *= powerFade * Brightness;
    fragBloom *= powerFade * Brightness;
    gl_FragDepth = entryDepth(ray);
}
