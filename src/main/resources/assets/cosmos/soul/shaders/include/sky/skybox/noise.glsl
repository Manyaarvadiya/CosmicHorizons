#ifndef COSMOS_GALAXY_NOISE
#define COSMOS_GALAXY_NOISE


uniform float Seed;

float pseudoRandom(float seedValue) {
    return fract(seedValue * 0.371 * fract(seedValue * 0.618 + 0.857) + 0.431);
}

float pseudoRandom(float paletteSeed, float paletteIndex, float channelIndex) {
    return pseudoRandom(channelIndex + pseudoRandom(paletteIndex + fract(paletteSeed * 7.2415) * 100.) * 100.);
}

vec3 generateGradient(float cellIndexHash, float seedOffset) {
    vec3 gradient = vec3(pseudoRandom(cellIndexHash), 0, 0);
    gradient.y = fract(gradient.x * (seedOffset + 3.));
    gradient.z = fract(gradient.y * (seedOffset+3.));
    return gradient;
}

// plain gradient noise, 8 corners. cellIndexHash is just the cell index dotted with a stride
float sampleNoiseField(vec3 samplePosition, float seedOffset) {
    vec3 cellFrac = fract(samplePosition);
    vec3 cellCorner= floor(samplePosition);
    vec3 stride=vec3(1.,37.,129.);
    float cellIndexHash = dot(cellCorner, stride);

    vec3 cornerGrads[8];
    cornerGrads[0] = generateGradient(cellIndexHash, seedOffset);
    cornerGrads[1] = generateGradient(cellIndexHash+stride.z, seedOffset);
    cornerGrads[2]=generateGradient(cellIndexHash + stride.y, seedOffset);
    cornerGrads[3] = generateGradient(cellIndexHash + stride.y + stride.z,seedOffset);
    cornerGrads[4] = generateGradient(cellIndexHash + stride.x, seedOffset);
    cornerGrads[5] = generateGradient(cellIndexHash+stride.x + stride.z, seedOffset);
    cornerGrads[6] = generateGradient(cellIndexHash + stride.x + stride.y, seedOffset);
    cornerGrads[7] = generateGradient(cellIndexHash + stride.x + stride.y+stride.z, seedOffset);

    vec3 smoothBlend = cellFrac*cellFrac * (3. - cellFrac - cellFrac);
    float corner000 = dot(cellFrac - vec3(0,0,0), cornerGrads[0] * 2. - 1.);
    float corner001 = dot(cellFrac - vec3(0,0,1), cornerGrads[1] * 2. - 1.);
    float corner010 = dot(cellFrac - vec3(0,1,0), cornerGrads[2] * 2. - 1.);
    float corner011=dot(cellFrac - vec3(0,1,1), cornerGrads[3] * 2. - 1.);
    float corner100 = dot(cellFrac - vec3(1,0,0), cornerGrads[4] * 2. - 1.);
    float corner101 = dot(cellFrac - vec3(1,0,1), cornerGrads[5] * 2. - 1.);
    float corner110 = dot(cellFrac - vec3(1,1,0), cornerGrads[6] * 2. - 1.);
    float corner111 = dot(cellFrac - vec3(1,1,1), cornerGrads[7] * 2. - 1.);

    return mix(
        mix(mix(corner000, corner001, smoothBlend.z), mix(corner010, corner011, smoothBlend.z), smoothBlend.y),
        mix(mix(corner100, corner101, smoothBlend.z), mix(corner110, corner111, smoothBlend.z), smoothBlend.y), smoothBlend.x)*0.6 + 0.6;
}

// 5 octaves, each one 2.2x finer and weighted down by its scale
float layeredNoiseField(vec3 samplePosition, float seedOffset) {
    float octaveScale = 1.;
    float octaveSum = 0.;
    for(float octaveIndex = 0.; octaveIndex < 5.; octaveIndex++) {
        octaveScale += octaveScale*1.2;
        octaveSum += sampleNoiseField(samplePosition * octaveScale, seedOffset + octaveIndex + 4.) / octaveScale;
    }
    return octaveSum;
}

// two noise values per call, one cell hash shared betwen them
vec2 sampleNoiseField2(vec3 samplePosition, float seedOffsetA, float seedOffsetB) {
    vec3 cellFrac = fract(samplePosition);
    vec3 cell = floor(samplePosition);
    float cellIndexHash = dot(cell, vec3(1.,37.,129.));

    float gradX0 = pseudoRandom(cellIndexHash);
    float gradX1 = pseudoRandom(cellIndexHash + 129.);
    float gradX2 = pseudoRandom(cellIndexHash+37.);
    float gradX3 = pseudoRandom(cellIndexHash+166.);
    float gradX4 = pseudoRandom(cellIndexHash + 1.);
    float gradX5 = pseudoRandom(cellIndexHash + 130.);
    float gradX6 = pseudoRandom(cellIndexHash + 38.);
    float gradX7 = pseudoRandom(cellIndexHash + 167.);

    vec3 blend = cellFrac * cellFrac*(3. - cellFrac - cellFrac);
    float gradMulA = seedOffsetA + 3.;
    float gradMulB = seedOffsetB + 3.;

    vec2 noisePair;
    // generateGradient inlined, same y/z derivation
    #define GRAD_DOT(gradX, cornerOffset, gradMul, dotOut) { \
        float gradY = fract(gradX*gradMul); float gradZ = fract(gradY * gradMul); \
        dotOut = dot(cellFrac - cornerOffset, vec3(gradX, gradY, gradZ) * 2. - 1.); }
    float dotA0,dotA1,dotA2,dotA3,dotA4,dotA5,dotA6,dotA7, dotB0,dotB1,dotB2,dotB3,dotB4,dotB5,dotB6,dotB7;
    GRAD_DOT(gradX0, vec3(0,0,0), gradMulA, dotA0) GRAD_DOT(gradX1, vec3(0,0,1), gradMulA, dotA1)
    GRAD_DOT(gradX2, vec3(0,1,0), gradMulA, dotA2) GRAD_DOT(gradX3, vec3(0,1,1), gradMulA, dotA3)
    GRAD_DOT(gradX4, vec3(1,0,0), gradMulA, dotA4) GRAD_DOT(gradX5, vec3(1,0,1), gradMulA, dotA5)
    GRAD_DOT(gradX6,vec3(1,1,0), gradMulA, dotA6) GRAD_DOT(gradX7, vec3(1,1,1), gradMulA, dotA7)
    GRAD_DOT(gradX0, vec3(0,0,0), gradMulB, dotB0) GRAD_DOT(gradX1, vec3(0,0,1), gradMulB, dotB1)
    GRAD_DOT(gradX2, vec3(0,1,0), gradMulB, dotB2) GRAD_DOT(gradX3, vec3(0,1,1), gradMulB, dotB3)
    GRAD_DOT(gradX4, vec3(1,0,0), gradMulB, dotB4) GRAD_DOT(gradX5, vec3(1,0,1), gradMulB, dotB5)
    GRAD_DOT(gradX6, vec3(1,1,0), gradMulB, dotB6) GRAD_DOT(gradX7, vec3(1,1,1), gradMulB, dotB7)
    #undef GRAD_DOT

    noisePair.x = mix(mix(mix(dotA0,dotA1,blend.z), mix(dotA2,dotA3,blend.z),blend.y),
                  mix(mix(dotA4,dotA5,blend.z), mix(dotA6,dotA7,blend.z), blend.y), blend.x) * 0.6 + 0.6;
    noisePair.y = mix(mix(mix(dotB0,dotB1,blend.z), mix(dotB2,dotB3,blend.z), blend.y),
                  mix(mix(dotB4,dotB5,blend.z), mix(dotB6,dotB7,blend.z), blend.y), blend.x) * 0.6 + 0.6;
    return noisePair;
}

// same octave loop as above, just both fields at once (second one now flips the seed)
vec2 layeredNoiseField2(vec3 samplePosition, float seedOffset) {
    float octaveScale = 1.;
    vec2 octaveSums=vec2(0.);
    for (float octaveIndex = 0.; octaveIndex < 5.; octaveIndex++) {
        octaveScale += octaveScale * 1.2;
        octaveSums += sampleNoiseField2(samplePosition*octaveScale,seedOffset + octaveIndex + 4., -seedOffset + octaveIndex + 4.) / octaveScale;
    }
    return octaveSums;
}

#endif