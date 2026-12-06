#ifndef COSMOS_BLACK_HOLE_HORIZON
#define COSMOS_BLACK_HOLE_HORIZON
#include "cosmos:math/sdf"

const float HORIZON_SURFACE = 0.365487995263;

float smoothMax(float maxInput,float softness) {
    return 0.5 * (maxInput+sqrt(maxInput * maxInput + softness));
}

float marchToHorizon(vec3 rayOrigin, vec3 rayDirection, float horizonRadius, out vec3 horizonCrossing, out vec3 closestPoint) {
    float rayDirLenSq = max(dot(rayDirection, rayDirection), 1e-9);
    float tClosest = -dot(rayOrigin, rayDirection) / rayDirLenSq;

    float searchRadius = 4.0;
    float tSearchLow = tClosest - searchRadius;
    float tSearchHigh = tClosest + searchRadius;


    // bisect on the derivative of the p^16 sum, 10 steps
    for (int i = 0; i < 10; i++) {
        float tMid = 0.5 * (tSearchLow+tSearchHigh);
        vec3 probePoint = rayOrigin + tMid * rayDirection;
        float p0 = probePoint.x, p1 = probePoint.y, p2 = probePoint.z;

        // p^15 per axis built from squarings, dir * p^15 summed is the derivative of the p^16 sum (16 dropped)
        float p0_2 = p0*p0, p1_2 = p1*p1, p2_2 = p2*p2;
        float p0_4 = p0_2*p0_2, p1_4 =p1_2*p1_2, p2_4 = p2_2*p2_2;
        float p0_8=p0_4*p0_4, p1_8 = p1_4*p1_4, p2_8 = p2_4*p2_4;
        float p0_12 = p0_8*p0_4, p1_12 = p1_8*p1_4, p2_12= p2_8*p2_4;
        float p0_15 = p0_12*p0_2*p0;
        float p1_15 = p1_12*p1_2*p1;
        float p2_15 = p2_12*p2_2*p2;
        float slopeAlongRay = rayDirection.x*p0_15 + rayDirection.y*p1_15 + rayDirection.z*p2_15;

        if (slopeAlongRay < 0.0) {
            tSearchLow = tMid;
        } else {
            tSearchHigh = tMid;
        }
    }

    float tNearest = 0.5 * (tSearchLow + tSearchHigh);
    tNearest = smoothMax(tNearest, 1e-10);

    closestPoint = rayOrigin + tNearest * rayDirection;
    float metric = super16ellipsoidSDF(closestPoint);

    if (metric >= horizonRadius) {
        horizonCrossing = closestPoint;
        return metric;
    }

    if(super16ellipsoidSDF(rayOrigin) <= horizonRadius) {
        horizonCrossing=rayOrigin;
        return metric;
    }

    float tOutside = 0.0;
    float tInside = tNearest;
    for (int i = 0; i < 12; i++) {
        float tMid = 0.5 * (tOutside + tInside);
        if (super16ellipsoidSDF(rayOrigin + tMid * rayDirection) > horizonRadius) {
            tOutside = tMid;
        } else {
            tInside = tMid;
        }
    }
    horizonCrossing = rayOrigin + tInside * rayDirection;
    return metric;
}

void resolveLensing(float metric, vec3 viewDirection, vec3 cameraPos,
out vec3 bentDir, out float lensStrength) {
    float warpedMetric = metric / max(1. - metric / 2., 0.);
    lensStrength = 1. / (warpedMetric * warpedMetric);

    vec3 holeDir = normalize(-cameraPos);
    float bendAmount = lensStrength / (1. + lensStrength);
    bentDir = mix(viewDirection,holeDir,bendAmount);
}

#endif