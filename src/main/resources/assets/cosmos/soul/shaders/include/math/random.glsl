#ifndef COSMOS_MATH_RANDOM
#define COSMOS_MATH_RANDOM

uint rand(inout uint rngState) {
    rngState = rngState * 747796405u + 2891336453u;
    uint packedWord = ((rngState >> ((rngState >> 28u) + 4u)) ^ rngState) * 277803737u;
    return (packedWord >> 22u) ^ packedWord;
}

float random(inout uint rngState) {
    return float(rand(rngState)) * (1.0 / float(0xffffffffu));
}

#endif