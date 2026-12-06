float thrustHash(float randomSeed) {
    return fract(randomSeed * (fract(randomSeed * 7.512 + 0.426) + 2.327) * 1.512 + 0.265);
}

float thrustHash2D(float xCell, float yCell) { return thrustHash(yCell + thrustHash(xCell) * 100.0); }

// hash the state, then the hash (times 100) becomes the next state
float consumeHash(inout float hashState) {
    float hashValue = thrustHash(hashState);
    hashState =hashValue * 100.0;
    return hashValue;
}
