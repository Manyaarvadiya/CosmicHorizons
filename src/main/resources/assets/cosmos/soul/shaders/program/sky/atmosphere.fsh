#version 330 core
#include "shade:soul"

in vec2 texCoord;

uniform vec2 OutSize;
uniform sampler2D LUT;
uniform vec3 SunDir;
uniform vec2 SunFlat;
uniform float TiltFactor;
uniform float SS_RainLevel;
uniform vec3 UnprojectX;
uniform vec3 UnprojectY;
uniform vec3 UnprojectZ;
uniform vec3 UnprojectW;
uniform vec3 UnprojectDenom;
uniform float UnprojectDenomW;
uniform float AuroraBlend;
uniform vec3 AuroraLow;
uniform vec3 AuroraHigh;
uniform vec2 AuroraDirA;
uniform vec2 AuroraDirB;
uniform float AuroraPhase;
uniform float AtmosphereFade;
uniform float StormBlend;
uniform float StormFlash;
uniform vec3 StormColor;
out vec4 fragColor;

// lut is 6 rows tall, the +0.5 lands on the middle of the row
vec3 paletteSample(float sunY, int row) {
    float sunU = sunY * 0.5+0.5;
    float rowV = (float(row) + 0.5) / 6.0;
    return texture(LUT, vec2(sunU, rowV)).rgb;
}

// view ray from the unproject uniforms, no inverse matrix in here
vec3 getRayDir() {
    vec2 ndc = texCoord*2.0 - 1.0;
    vec3 unprojectedPoint = UnprojectX * ndc.x + UnprojectY * ndc.y+UnprojectZ + UnprojectW;
    float denom = dot(UnprojectDenom, vec3(ndc, 1.0)) + UnprojectDenomW;
    return normalize(unprojectedPoint / denom);
}

const float STORM_NEAR = 0.85;
const float STORM_UP = 0.4;
const vec3 STORM_FLASH = vec3(0.34, 0.31, 0.46);

// storm deck is a bit thinner near the horizon (STORM_NEAR) and fully closed overhead
vec3 stormSky(vec3 skyColor, float rayY) {
    float verticalAmount = clamp(abs(rayY), 0.0, 1.0);
    float cover=StormBlend * mix(STORM_NEAR, 1.0, smoothstep(0.0, STORM_UP, verticalAmount));
    vec3 stormDeck = StormColor * mix(1.0, 0.55, pow(verticalAmount, 0.6));
    skyColor = mix(skyColor, stormDeck, cover);
    // lightning is added on top so it can go over the deck
    return skyColor + STORM_FLASH*StormFlash * mix(0.6, 1.0, verticalAmount);
}


// up is abs() on purpose, the curtain mirrors below the horizon, side just dims that half
vec3 auroraGlow(vec3 rayDir) {
    vec2 horizontalDirection = rayDir.xz / max(length(rayDir.xz), 1e-4);
    float azimuth = atan(rayDir.z, rayDir.x);
    float absHeight = abs(rayDir.y);
    float sideFade=mix(0.7,1.0, smoothstep(-0.06, 0.06, rayDir.y));

    float alongA = abs(dot(horizontalDirection, AuroraDirA));
    float alongB = abs(dot(horizontalDirection, AuroraDirB));
    float reach = 0.4 + 0.6 * max(alongA * alongA, 0.7 * alongB * alongB);

    // 3 sines at different frequencies so the rays dont look like a pattern
    float rayShimmer = 0.5
    + 0.26 * sin(azimuth*7.0 + absHeight*2.0 + AuroraPhase * 1.6)
    + 0.16 * sin(azimuth * 13.0 - absHeight * 3.0 - AuroraPhase * 2.3)
    + 0.08 * sin(azimuth * 23.0 + AuroraPhase * 3.1);
    rayShimmer = clamp(rayShimmer, 0.0, 1.0);

    float curtainTip = 0.35 + 0.6 * reach * (0.55 + 0.45 * rayShimmer);
    float veilFall = 1.0 - smoothstep(0.0, curtainTip, absHeight);
    float veil = veilFall * veilFall * (0.45 + 0.55 * rayShimmer) * reach;
    float horizonHem = exp(-absHeight * 7.0) * (0.4 + 0.6 * reach);

    float poleFactor = 1.0 - smoothstep(0.7, 1.0, absHeight);
    float topRise = smoothstep(0.0,1.0,absHeight);
    float drift = 1.0 - (0.15 - 0.15*sin(azimuth * 2.0 + AuroraPhase * 1.2)) * poleFactor;
    float topGlow = (0.25 + 0.75 * topRise) * drift * 0.5;

    float blendUp = smoothstep(0.0, 0.8, absHeight);
    vec3 veilTint= mix(AuroraLow,AuroraHigh, 0.3 * blendUp);
    vec3 topTint = mix(AuroraLow, AuroraHigh, 0.5 + 0.5 * blendUp);

    float veilMix = 1.0 - smoothstep(0.3, 0.9, absHeight);
    vec3 glowColor = veilTint * (veil * 1.1 + horizonHem * 0.45) * veilMix + topTint * topGlow * (1.0 - 0.5 * veilMix);

    return glowColor*sideFade;
}

void main() {
    float sunY = SunDir.y;
    vec3 rayDir = getRayDir();
    vec3 zenithColor = paletteSample(sunY, 0);
    vec3 midColor = paletteSample(sunY, 1);
    vec3 horizonColor = paletteSample(sunY, 2);
    vec3 fogColor = paletteSample(sunY, 3);
    vec3 glowTint = paletteSample(sunY,4);
    vec3 scatterParam = paletteSample(sunY, 5);
    // row 5 is packed, see the lut shader
    float glowStr = scatterParam.x;
    float glowSharp = scatterParam.y * 10.0;
    float limbWarm = scatterParam.z;

    // tilted planets: the horizon leans toward the sun side, so use this instead of rayDir.y from here on
    float horizAlign = dot(rayDir.xz / max(length(rayDir.xz), 1e-4), SunFlat);
    float rayYTilted = rayDir.y - horizAlign*TiltFactor;
    vec3 skyColor;
    if(rayYTilted >= 0.0) {
        float rayDistance = clamp(rayYTilted, 0.0, 1.0);
        // pow(x, 5) written out
        float oneMinus = 1.0 - rayDistance;
        float oneMinusSq = oneMinus * oneMinus;
        float lowBlend = 1.0 - oneMinusSq * oneMinusSq * oneMinus;
        float highBlend = pow(rayDistance, 0.75);
        skyColor = mix(mix(horizonColor, midColor, lowBlend), zenithColor, highBlend);
    }else {
        skyColor = mix(horizonColor, fogColor, pow(clamp(-rayYTilted, 0.0, 1.0), 0.4));
    }

    // glow in the horizon and gets stronger toward the sun, the pow 40 is the tight glare right around it
    float horizonBand = exp(-abs(rayYTilted) * glowSharp);
    float sunAlign = clamp(dot(rayDir, SunDir), 0.0, 1.0);
    float sunAlign2 = sunAlign * sunAlign;
    float sunAlign4 = sunAlign2 * sunAlign2;
    float sunAlign8 = sunAlign4 * sunAlign4;
    float sunAlign16 = sunAlign8 * sunAlign8;
    float sunAlign32 = sunAlign16 * sunAlign16;
    float ambientLobe = horizonBand * sunAlign4;
    float sunGlareLobe = sunAlign32 * sunAlign8;
    float scatterAmt = ambientLobe * glowStr * 0.75 + sunGlareLobe * glowStr * 1.3;
    skyColor=mix(skyColor, glowTint,clamp(scatterAmt, 0.0, 0.7));

    // pulls the colour toward the horizon colour right at the horizon line
    float limb = (1.0 - clamp(abs(rayYTilted) * 4.0, 0.0, 1.0)) * limbWarm;
    skyColor = mix(skyColor, horizonColor, limb);

    // skip the storm / aurora math when they are basically off
    if (StormBlend > 0.001) {
        skyColor = stormSky(skyColor, rayYTilted);
    }

    if (AuroraBlend > 0.001) {
        skyColor += auroraGlow(rayDir);
    }

    // gamma encode, full rain darkens the sky down to half
    skyColor = pow(clamp(skyColor, 0.0, 1.0), vec3(1.0 / 2.2));
    fragColor=vec4(skyColor * ((1.0 - SS_RainLevel)*0.5 + 0.5), AtmosphereFade);
}
