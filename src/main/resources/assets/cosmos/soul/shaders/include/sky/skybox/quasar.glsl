#ifndef COSMOS_GALAXY_QUASAR
#define COSMOS_GALAXY_QUASAR
#include "cosmos:sky/skybox/noise"

vec3 evaluateQuasarJetPoint(vec3 galaxyPosition, vec3 quasarColor, float axisDist) {
    float absY = abs(galaxyPosition.y);

    const float maxHeight = 0.85;
    float taper = clamp(1. - absY / maxHeight, 0., 1.);
    float sharpness = mix(2500., 500., taper);

    float axisDistSq = axisDist * axisDist;

    // core is widest at the disc and pinhes in (and fades) higher up
    float core = exp(-axisDistSq * sharpness) * taper;
    float glow = exp(-axisDist * mix(45., 18., taper)) * 0.6 * taper;

    float heightFade = exp(-absY * 2.2);
    float heightFadeSq = heightFade * heightFade;
    float heightFadePeak = heightFadeSq * heightFadeSq * heightFadeSq * heightFadeSq * heightFadeSq;

    // extra kick right in the middle
    float centreBoost = 1. + 2.5 * heightFadePeak * (axisDistSq < 0.02 ? 1. - axisDistSq * 50. : 0.);

    vec3 tintedColour = mix(quasarColor, mix(quasarColor, vec3(1.), 0.7), core);

    return (core + glow)*centreBoost * tintedColour;
}

vec3 evaluateQuasarShinePoint(vec3 galaxyPosition, vec3 quasarColor) {
    float absY = abs(galaxyPosition.y);
    float heightFade = exp(-absY * 2.2);
    float heightFadeSq = heightFade * heightFade;
    float heightFadePeak = heightFadeSq*heightFadeSq * heightFadeSq*heightFadeSq * heightFadeSq;

    float shineRadial = max(1. - dot(galaxyPosition.xz, galaxyPosition.xz) * 18., 0.);
    float shineDisc = heightFadePeak * shineRadial * shineRadial;
    return mix(quasarColor, vec3(1.), 0.85) * shineDisc;
}

vec3 evaluateQuasarBeam(vec3 prevPos, vec3 currPos, vec3 quasarColor) {
    float axisDistCurr = abs(currPos.x) + abs(currPos.z);
    float absYCurr = abs(currPos.y);
    float axisDistPrev= abs(prevPos.x) + abs(prevPos.z);
    float absYPrev = abs(prevPos.y);

    // segment is far from both the jet axis and the disc plane
    if(min(axisDistCurr, axisDistPrev) > 0.6 && min(absYCurr, absYPrev) > 0.9) {
        return vec3(0.);
    }

    vec3 beam = vec3(0.);


    // closest point on the segment to the jet axis (xz only)...
    vec2 xzPrev = prevPos.xz;
    vec2 xzDelta = currPos.xz - xzPrev;
    float xzDenom = dot(xzDelta, xzDelta);
    float tAxis = xzDenom > 1e-8 ? clamp(-dot(xzPrev, xzDelta) / xzDenom, 0., 1.) : 0.5;
    vec3 axisClosest = mix(prevPos, currPos, tAxis);
    float axisClosestDist = abs(axisClosest.x) + abs(axisClosest.z);
    beam += evaluateQuasarJetPoint(axisClosest, quasarColor, axisClosestDist);

    // ...and where it crosses y = 0
    float yDelta = currPos.y - prevPos.y;
    float tPlane = abs(yDelta) > 1e-8 ? clamp(-prevPos.y / yDelta, 0., 1.) : 0.5;
    vec3 planeClosest = mix(prevPos, currPos, tPlane);

    if (dot(planeClosest.xz, planeClosest.xz) * 18. < 1.) {
        beam += evaluateQuasarShinePoint(planeClosest, quasarColor) * 0.5;
    }

    return beam * 30.;
}

#endif
