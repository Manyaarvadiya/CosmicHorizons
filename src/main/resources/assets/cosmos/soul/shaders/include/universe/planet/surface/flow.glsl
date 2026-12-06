#ifndef COSMOS_SURFACE_FLOW
#define COSMOS_SURFACE_FLOW

#include "cosmos:common/time"

vec4 flowedAlbedo(sampler2D albedoMap, sampler2D flowMap,vec2 uv, vec4 staticBase, float flowSpeed, float intensity) {
    vec2 flowDirection = texture(flowMap, uv).xy;
    flowDirection = (flowDirection - 0.5) * 2.0;
    flowDirection.x = -flowDirection.x;

    float flowLengthSquared = dot(flowDirection, flowDirection);
    if(flowLengthSquared < 0.0001)
    return staticBase;

    float phaseA = fract(SS_GameTime * 0.005 * flowSpeed);
    float phaseB = phaseA + 0.5;
    if (phaseB >= 1.0) phaseB -= 1.0;
    float phaseMix = abs(phaseA * 2.0 - 1.0);

    vec2 scaledFlow = flowDirection * intensity;
    vec4 sampleA = texture(albedoMap, uv + scaledFlow * phaseA);
    vec4 sampleB =texture(albedoMap, uv + scaledFlow * phaseB);
    vec4 flowed = mix(sampleA, sampleB, phaseMix);

    return flowed.a >= 0.99 ? flowed : staticBase;
}

#endif