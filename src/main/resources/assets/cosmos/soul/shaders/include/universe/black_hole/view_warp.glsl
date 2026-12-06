#ifndef COSMOS_BLACK_HOLE_VIEW_WARP
#define COSMOS_BLACK_HOLE_VIEW_WARP

#include "cosmos:common/time"
#include "cosmos:common/local_ray"
#include "cosmos:math/sdf"
#include "cosmos:universe/black_hole/background"
#include "cosmos:universe/black_hole/horizon"
#include "cosmos:universe/black_hole/photon_ring"

layout(location = 0) out vec4 fragColor;

void renderBlackHole() {
    // fixed size, no Disc uniform in this one
    float volumeSize=1.2 + 1.0;
    vec3 viewDirection= normalize(local.fragmentPosition - local.cameraOrigin);
    vec3 cameraPos= local.cameraOrigin * volumeSize * 2.;


    if (super16ellipsoidSDF(cameraPos) <= HORIZON_SURFACE) {
        fragColor = vec4(0, 0, 0, 1);
        return;
    }

    vec3 horizonCrossing;
    vec3 closestPoint;
    vec3 bentDirection;
    float lensStrength;
    float metric = marchToHorizon(cameraPos, viewDirection, HORIZON_SURFACE, horizonCrossing, closestPoint);

    resolveLensing(metric, viewDirection, cameraPos, bentDirection, lensStrength);

    fragColor=vec4(sampleBackground(bentDirection).xyz, 1.);

    if (lensStrength > 5.) {
        vec3 ringGlow = photonRingGlow(metric, closestPoint, vec3(1.0),vec3(1.0), SS_GameTime, 1.0);
        fragColor = vec4(ringGlow, 1);
    }
}

#endif