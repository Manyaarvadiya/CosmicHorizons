#ifndef COSMOS_CLOUD_BAKED_DENSITY
#define COSMOS_CLOUD_BAKED_DENSITY

#include "cosmos:universe/planet/cloud/varying"
#include "cosmos:universe/planet/cloud/atlas"

uniform float Density;
// how wide a face of the atlas is (the bake fbo of this planet is 3 x 2 faces, nothing else lives in it)
uniform float AtlasFace;
// the 3 colour channels of the atlas are 3 keyframes of the morph (a ring, see params.glsl), baked once
uniform sampler2D CloudBake;

// different parts of the planet sit at different places on the ring, so the clouds do not all fade together.
// it is a function of the spun direction, so it stays glued to the clouds when the planet spins
float ringSkew(vec3 direction) {
    return 0.55 * (sin(direction.x * 2.3 + direction.y * 1.7) + sin(direction.z * 3.1 - direction.x * 1.3 + 1.9));
}

// fade from one keyframe into the next, centred on the mean of a field and scaled back up by
// 1 / sqrt(w1^2 + w2^2) so the contrast of the clouds stays the same half way through a fade (a plain mix
// of two independent fields has only 70% of the spread there and the sky would clear up in the middle of every fade)
float ringShape(vec3 keyframes, float ringPosition) {
    float firstKeyframe = min(floor(ringPosition), 2.0);
    float blend = ringPosition - firstKeyframe;
    blend = blend * blend * (3.0 - 2.0 * blend);
    vec3 channels = vec3(0.0, 1.0, 2.0);
    vec3 fromWeights = vec3(equal(channels, vec3(firstKeyframe)));
    vec3 toWeights = vec3(equal(channels, vec3(mod(firstKeyframe + 1.0, 3.0))));
    vec3 weights = fromWeights * (1.0 - blend) + toWeights * blend;
    return KEYFRAME_MEAN + (dot(keyframes, weights) - KEYFRAME_MEAN) * inversesqrt(dot(weights, weights));
}

// one fetch. the 512 pixel snap is the same as the direct shader, only the noise comes out of the atlas
float getCloudDensity() {
    vec3 snappedPos = floor(io.localpos * 512.00512) * 0.001953125;
    // the spin turns the lookup, the field itself stays put (see bake_field.glsl)
    vec3 spunPos = vec3(
        snappedPos.x * io.timeTerms.x + snappedPos.z * io.timeTerms.y,
        snappedPos.y,
        snappedPos.z * io.timeTerms.x - snappedPos.x * io.timeTerms.y
    );
    vec3 fieldDirection = normalize(spunPos);
    vec3 keyframes = textureLod(CloudBake, cloudDirectionToAtlasUv(fieldDirection, AtlasFace), 0.0).rgb;
    // timeTerms.z = where the ring is, timeTerms.w = 0 when the morph clock does not move (no skew then, the
    // planet just shows keyframe 0)
    float ringPosition = mod(io.timeTerms.z + io.timeTerms.w * ringSkew(fieldDirection), 3.0);
    float cloudShape = ringShape(keyframes, ringPosition);

    float density = smoothstep(Density, Density + 0.07, cloudShape);
    density = pow(density, 1.3);
    return floor(density * 8.0) / 8.0;
}

#endif
