#version 330 core

in vec2 texCoord;

uniform sampler2D CosmosSkySampler;
uniform sampler2D CosmosBloomSampler;
uniform sampler2D CosmosDepthSampler;
uniform sampler2D DepthSampler;
uniform sampler2D DhDepthSampler;

// SkyMode 0 = planet with air, pack sky stays and ours goes on top
// 1 = space or airless, ours replaces the whole thing
uniform int SkyMode;
uniform float SpaceReveal;

uniform int DhEnabled;
uniform int DhReverseZ;
uniform int DhZeroToOne;
uniform float DhLodVisibility;
uniform float DhHorizonDirectionY;
uniform float DhHorizonHideAmount;
uniform mat4 DhScreenToEyeMatrix;

#include "cosmos:compat/dh"

layout(location = 0) out vec4 fragColor;
layout(location = 2) out vec4 fragBloom;

void main() {
    ivec2 pixel = ivec2(gl_FragCoord.xy);
    float mcDepth = texelFetch(DepthSampler, pixel, 0).r;
    if (mcDepth < 0.999999) {
        discard;
    }

    // share of our sky that is still visible after the lods covered part of it
    float skyStillVisible = 1.0;
    bool lodDrawnHere = false;

    if (DhEnabled != 0) {
        float dhDepth = readDhDepth(DhDepthSampler, texCoord);
        if (dhDrewPixel(dhDepth, DhReverseZ)) {
            lodDrawnHere = true;
            // on the ground the lods just cover the sky
            if (DhLodVisibility >= 0.998 && DhHorizonHideAmount <= 0.002) {
                discard;
            }
            float horizonVisibility = 1.0;
            vec3 eyeToLod;
            if (DhHorizonHideAmount > 0.002 && dhEyeToSurface(DhScreenToEyeMatrix, texCoord * 2.0 - 1.0, dhDepth, DhZeroToOne, eyeToLod)) {
                horizonVisibility = dhHorizonVisibility(eyeToLod, DhHorizonDirectionY, DhHorizonHideAmount);
            }
            float lodCover = clamp(DhLodVisibility * horizonVisibility, 0.0, 1.0);
            skyStillVisible = 1.0 - lodCover;
            if (skyStillVisible <= 0.001) {
                discard;
            }
        }
    }

    vec4 ourSky = texelFetch(CosmosSkySampler, pixel, 0);
    vec4 ourSkyGlow = texelFetch(CosmosBloomSampler, pixel, 0);

    // premultiplied. dont force alpha up where cosmos depth was written, planet rims go dark. stars are hdr so they still show on the pack sky
    float packSkyReplaced = (SkyMode != 0) ? 1.0 : clamp(SpaceReveal, 0.0, 1.0);

    // where a lod is half there our sky fades in over it too, not only over the empty sky
    float overlayAlpha = lodDrawnHere
            ? mix(packSkyReplaced, 1.0, smoothstep(0.0, 0.35, 1.0 - skyStillVisible)) * skyStillVisible
            : packSkyReplaced;

    fragColor = vec4(ourSky.rgb * skyStillVisible, overlayAlpha);
    fragBloom = vec4(ourSkyGlow.rgb * skyStillVisible, 1.0);
}
