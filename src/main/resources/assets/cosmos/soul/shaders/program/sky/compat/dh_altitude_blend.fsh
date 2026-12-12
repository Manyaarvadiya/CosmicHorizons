#version 330 core

in vec2 texCoord;

uniform sampler2D SkySnapshotSampler;
uniform sampler2D DepthSampler;
uniform sampler2D DhDepthSampler;
uniform int DhReverseZ;
uniform int DhZeroToOne;
uniform float DhLodVisibility;
uniform float DhHorizonDirectionY;
uniform float DhHorizonHideAmount;
uniform mat4 DhScreenToEyeMatrix;

#include "cosmos:compat/dh"

layout(location = 0) out vec4 fragColor;

void main() {
    float mcDepth = texelFetch(DepthSampler, ivec2(gl_FragCoord.xy), 0).r;
    if (mcDepth < 1.0) discard;

    float dhDepth = readDhDepth(DhDepthSampler, texCoord);
    if (!dhDrewPixel(dhDepth, DhReverseZ)) discard;

    // lod pixels past the planet horizon dont count as covering the sky
    float horizonVisibility = 1.0;
    vec3 eyeToLod;
    if (DhHorizonHideAmount > 0.001 && dhEyeToSurface(DhScreenToEyeMatrix, texCoord * 2.0 - 1.0, dhDepth, DhZeroToOne, eyeToLod)) {
        horizonVisibility = dhHorizonVisibility(eyeToLod, DhHorizonDirectionY, DhHorizonHideAmount);
    }

    // the sky copy is drawn back over the lod, as strong as the lod is gone
    float skyComesBack = clamp(1.0 - DhLodVisibility * horizonVisibility, 0.0, 1.0);
    if (skyComesBack <= 0.001) discard;

    vec3 savedSky = texture(SkySnapshotSampler, texCoord).rgb;
    fragColor = vec4(savedSky, skyComesBack);
}
