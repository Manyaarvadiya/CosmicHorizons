#ifndef COSMOS_BLACK_HOLE_VIEW_DISC
#define COSMOS_BLACK_HOLE_VIEW_DISC

#include "cosmos:common/time"
#include "cosmos:common/targets"
#include "cosmos:common/local_ray"
#include "cosmos:math/sdf"
#include "cosmos:math/intersect"
#include "cosmos:universe/black_hole/background"
#include "cosmos:universe/black_hole/horizon"
#include "cosmos:universe/black_hole/photon_ring"
#include "cosmos:universe/black_hole/accretion_disk"

void renderBlackHole() {
    fragBloom = vec4(0.0);
    vec3 inner, middle, outer, bloomColor;
    resolveDiskColors(inner, middle, outer, bloomColor);


    float volumeSize = Disc.Params.x * 1.5 + 1.0;

    vec3 viewDirection = normalize(local.fragmentPosition - local.cameraOrigin);
    vec3 cameraPos = local.cameraOrigin * volumeSize * 2.;

    if (super16ellipsoidSDF(cameraPos) <= HORIZON_SURFACE) {
        fragColor = vec4(0, 0, 0, 1);
        fragBloom = vec4(0);
        return;
    }

    vec3 horizonCrossing;
    vec3 closestPoint;
    vec3 bentDirection;
    float lensStrength;
    float metric = marchToHorizon(cameraPos, viewDirection, HORIZON_SURFACE, horizonCrossing, closestPoint);

    resolveLensing(metric, viewDirection, cameraPos,bentDirection, lensStrength);

    float bloomFall = max(1. - metric, 0.);
    vec4 bloomGlow = vec4(bloomColor * 1.12 * bloomFall * bloomFall * Disc.BloomStrength, 0.);

    fragColor = vec4(sampleBackground(bentDirection).xyz, 1.) + bloomGlow;

    vec4 diskResult;
    bool hitDisk = applyDiskPass(Ray(cameraPos, viewDirection), volumeSize, lensStrength,
                                 horizonCrossing, cameraPos,
                                 inner, middle, outer,
                                 diskResult, bloomGlow);
    if (hitDisk) {
        fragColor = diskResult;
        fragBloom = diskResult / 2.3;
    } else if (lensStrength > 5.) {
        vec3 ringGlow = photonRingGlow(metric, closestPoint, inner, middle, SS_GameTime, Disc.Params.y);
        fragColor = vec4(ringGlow, 1);
        fragBloom=vec4(ringGlow, 1) / 1.25;
    } else {
        // walk the ray to the far side (length of cameraPos) and check the disc from there
        vec3 undersideOrigin = rayAt(Ray(cameraPos, viewDirection), length(cameraPos));
        vec3 undersideDirection = mix(viewDirection, normalize(-undersideOrigin), lensStrength / 5.);

        Ray undersideRay = Ray(undersideOrigin, undersideDirection);
        float undersideT = rayBoxIntersect(undersideRay, diskSlab(volumeSize)).x;

        if (undersideT > 0.) {
            vec3 undersideColor = computeDiskColor(
                rayAt(undersideRay, undersideT).xz,
                inner, middle, outer
            );
            if (length(undersideColor) > 0.) {
                fragColor = vec4(undersideColor, 1) + bloomGlow * 0.3;
                fragBloom = vec4(undersideColor, 1) / 2.35;
            }
        }
    }
}

#endif