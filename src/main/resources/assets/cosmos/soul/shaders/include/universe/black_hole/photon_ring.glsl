#ifndef COSMOS_BLACK_HOLE_PHOTON_RING
#define COSMOS_BLACK_HOLE_PHOTON_RING

#include "cosmos:universe/black_hole/horizon"

const float RING_RADIUS = HORIZON_SURFACE * 0.85;
const float RING_INNER_SOFT = HORIZON_SURFACE*0.025;
const float RING_OUTER_SOFT = HORIZON_SURFACE * 0.008;
const float RING_INTENSITY = 0.9;

vec3 photonRingGlow(float metric, vec3 closestPoint, vec3 innerColor, vec3 middleColor,
                    float gameTime, float accretionSpeed) {
    // wider falloff on the inside of the ring than the outside
    float edgeSoftness = metric <= RING_RADIUS ? RING_INNER_SOFT : RING_OUTER_SOFT;
    float falloffT = clamp(abs(metric-RING_RADIUS) / edgeSoftness,0.0, 1.0);
    float ringLine = 1.0 - smoothstep(0.0, 1.0, falloffT);

    if (ringLine <= 0.0) return vec3(0.0);

    float planeCloseness = 1.0 - smoothstep(0.0, HORIZON_SURFACE * 0.6, abs(closestPoint.y));
    vec3 ringColor = mix(middleColor, innerColor, planeCloseness);

    float azimuth = atan(closestPoint.z, closestPoint.x);
    // same time scale as the disc spin in accretion_disk
    float spinTravel=gameTime / 20. * accretionSpeed * 0.8;
    float ringWave = 0.75 + 0.25 * cos(azimuth * 3.0 - spinTravel);

    return ringColor * ringLine * ringWave * RING_INTENSITY;
}

#endif