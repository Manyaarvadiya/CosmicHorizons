#version 330 core
in FLARE_OUT {
    vec2 localUV;
    vec2 uv;
    vec2 sunScreenPos;
    vec3 sunColor;
    float bloomVisibility;
    float ghostVisibility;
} flare_in;

flat in int element;

uniform sampler2D FlareAtlas;
out vec4 fragColor;
const int BLOOM = 0;
const int GHOSTR = 1;
const int GHOSTB = 2;

const float GHOST_U0 = 1.0 / 3.0;
const float CORE_U0 = 2.0 / 3.0;
const float CELL_W = 1.0 / 3.0;
const float CELL_MARGIN=0.0015;
const float CORE_PUSH = 0.025;

const float BIG_GHOST_BRIGHTNESS = 0.65;

float sampleCell(vec2 point2D, float firstU) {
    vec2 cellUV = point2D*0.5 + 0.5;
    vec2 edgeRange = min(cellUV, 1.0-cellUV);
    float fadeAmount = smoothstep(0.0, 0.16, min(edgeRange.x, edgeRange.y));
    if (fadeAmount <= 0.0) return 0.0;

    vec2 clampedLocal = clamp(cellUV, CELL_MARGIN, 1.0 - CELL_MARGIN);
    vec2 atlasUV=vec2(firstU + clampedLocal.x * CELL_W, clampedLocal.y);
    return texture(FlareAtlas, atlasUV).r * fadeAmount;
}
float bloomCore(vec2 uv, vec2 sunScreenPosition) {
    vec2 towardFragment = uv - sunScreenPosition;
    float distanceSquared = dot(towardFragment, towardFragment);
    float inverseDistance = inversesqrt(max(distanceSquared,1e-12));
    float distanceValue = distanceSquared * inverseDistance;

    float glowAmount = 1.0 / (distanceValue * 25.0 + 1.0);
    glowAmount *= glowAmount;
    glowAmount += glowAmount * (sin(atan(towardFragment.y, towardFragment.x) * 12.0 + 0.6672)*0.1 + pow(distanceValue,0.1) * 0.1 + 0.8);
    return glowAmount;
}

// uv scaled by its own length
vec2 ghostShared(vec2 uv, out float uvLength) {
    uvLength = sqrt(dot(uv, uv));
    return uv * uvLength;
}

float ghost(vec2 uv, vec2 sunScreenPosition, float pullFactor, float bigGhostWeight, float coreGhostWeight, float coreGhostMix) {
    float uvLength;
    vec2 uvScaled =ghostShared(uv, uvLength);

    vec2 bigCoord = uvScaled + pullFactor * sunScreenPosition;
    float bigGhost = sampleCell(bigCoord, GHOST_U0) * bigGhostWeight * BIG_GHOST_BRIGHTNESS;

    vec2 coreCoord = uv * 1.25 - uvScaled*0.5 + CORE_PUSH*sunScreenPosition;
    float coreGhost=sampleCell(coreCoord, CORE_U0) * coreGhostWeight;
    return bigGhost + coreGhost * coreGhostMix;
}

float edgeFadeBloom(vec2 quadLocalPosition) {
    float radius = length(quadLocalPosition);
    return 1.0 - smoothstep(0.55, 1.0, radius);
}

float edgeFadeGhost(vec2 quadLocalPosition) {
    float radius =length(quadLocalPosition);
    return 1.0 - smoothstep(0.85, 1.0, radius);
}

float dither(vec2 fragCoord) {
    vec3 hashedCoord = fract(vec3(fragCoord.xyx) * 0.1031);
    hashedCoord += dot(hashedCoord, hashedCoord.yzx + 33.33);
    return (fract((hashedCoord.x + hashedCoord.y) * hashedCoord.z) - 0.5) / 255.0;
}

void main() {
    float fadeAmount =element == BLOOM ? edgeFadeBloom(flare_in.localUV) : edgeFadeGhost(flare_in.localUV);
    if (fadeAmount <= 0.0) discard;
    vec3 flareRgb;

    if (element == BLOOM) {
        float bloomValue =bloomCore(flare_in.uv, flare_in.sunScreenPos);
        flareRgb=vec3(bloomValue) * fadeAmount * flare_in.bloomVisibility * flare_in.sunColor;
    } else if (element == GHOSTR) {
        float redGhost = ghost(flare_in.uv, flare_in.sunScreenPos, 0.30, 0.25, 0.06, 1.0);
        flareRgb = vec3(redGhost,redGhost * 0.5, 0.0) * fadeAmount * flare_in.ghostVisibility * flare_in.sunColor;
    } else {
        float blueGhost=ghost(flare_in.uv, flare_in.sunScreenPos, 0.40, 0.21, 0.06, 0.6);
        flareRgb = vec3(0.0, blueGhost * 0.5, blueGhost) * fadeAmount * flare_in.ghostVisibility*flare_in.sunColor;
    }

    flareRgb = pow(max(flareRgb, 0.0), vec3(1.0/1.2));

    float peakChannel = max(flareRgb.r, max(flareRgb.g, flareRgb.b));
    // dither only mid range, strongest arround lum 0.5
    float ditherStrength = smoothstep(0.0, 0.5, peakChannel) * (1.0 - smoothstep(0.5, 1.0, peakChannel));
    flareRgb += dither(gl_FragCoord.xy) * ditherStrength * 2.0;

    fragColor = vec4(flareRgb / 1.125, 1.0);
}
