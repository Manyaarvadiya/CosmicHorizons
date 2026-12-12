#version 330 core

in vec2 texCoord;

uniform sampler2D DepthSampler;
uniform sampler2D AtmosphereSampler;
uniform sampler2D DhDepthSampler;
uniform vec3 UnprojectX;
uniform vec3 UnprojectY;
uniform vec3 UnprojectZ;
uniform vec3 UnprojectW;
uniform vec3 UnprojectDenom;
uniform float UnprojectDenomW;
uniform vec3 FogParams;
uniform float AmbientFade;
// x = projection m22, y = projection m32, z = longest view ray per unit of forward depth (0 turns the early out off)
uniform vec3 DepthCull;
uniform int DhEnabled;
uniform int DhReverseZ;
uniform int DhZeroToOne;
uniform float DhLodVisibility;
uniform float DhHorizonDirectionY;
uniform float DhHorizonHideAmount;
uniform mat4 DhScreenToEyeMatrix;

layout(location = 0) out vec4 fragColor;

#include "cosmos:compat/dh"

void main() {
    float vanillaBlockDepth = texelFetch(DepthSampler, ivec2(gl_FragCoord.xy), 0).r;
    vec2 screenSpot = texCoord * 2.0 - 1.0;
    vec3 eyeToSurface;
    float fogStrengthHere = 1.0;

    if (vanillaBlockDepth < 1.0) {
        // cheap early out: a pixel can never be further than straightAheadDistance * rayScale, so if even that is inside the fog start there is nothing to do
        if (DepthCull.z > 0.0) {
            float straightAheadDistance = abs(DepthCull.y / (vanillaBlockDepth * 2.0 - 1.0 + DepthCull.x));
            if (straightAheadDistance * DepthCull.z <= FogParams.y) discard;
        }

        float blockZForUnproject = vanillaBlockDepth * 2.0 - 1.0;
        vec3 surfaceBeforeDivide = UnprojectX * screenSpot.x + UnprojectY * screenSpot.y + UnprojectZ * blockZForUnproject + UnprojectW;
        float perspectiveDivider = dot(UnprojectDenom, vec3(screenSpot, blockZForUnproject)) + UnprojectDenomW;
        eyeToSurface = surfaceBeforeDivide / perspectiveDivider;
    } else if (DhEnabled != 0) {
        // no vanilla block here, so the fog goes on the lod if dh drew one
        float dhDepth = readDhDepth(DhDepthSampler, texCoord);
        if (!dhDrewPixel(dhDepth, DhReverseZ)) discard;
        if (!dhEyeToSurface(DhScreenToEyeMatrix, screenSpot, dhDepth, DhZeroToOne, eyeToSurface)) discard;

        // lods past the planet horizon get no fog, they are hidden anyway
        float horizonVisibility = 1.0;
        if (DhHorizonHideAmount > 0.001) horizonVisibility = dhHorizonVisibility(eyeToSurface, DhHorizonDirectionY, DhHorizonHideAmount);
        fogStrengthHere = DhLodVisibility * horizonVisibility;
        if (fogStrengthHere <= 0.001) discard;
    } else {
        discard;
    }

    // cylinder shaped distance, height does not add on top of the horizontal one
    float roundFogDistSq = max(dot(eyeToSurface.xz, eyeToSurface.xz), eyeToSurface.y * eyeToSurface.y);

    // FogParams.x is a squared distance, closer than that gets no fog and we skip the sqrt
    if (roundFogDistSq <= FogParams.x) {
        discard;
    }

    float fogRamp = clamp((sqrt(roundFogDistSq) - FogParams.y) * FogParams.z, 0.0, 1.0);
    float finalFogAlpha = fogRamp * fogRamp * (3.0 - 2.0 * fogRamp) * fogStrengthHere;
    if (finalFogAlpha <= 0.001) discard;
    fragColor = vec4(texture(AtmosphereSampler, texCoord).rgb * AmbientFade, finalFogAlpha);
}
