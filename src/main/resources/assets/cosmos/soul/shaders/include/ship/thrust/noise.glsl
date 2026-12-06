float valueNoise(vec2 point2D) {
    vec2 cellCoordinate = floor(point2D), cellFrac = fract(point2D);
    float bottomLeft = thrustHash2D(cellCoordinate.x, cellCoordinate.y);
    float bottomRight = thrustHash2D(cellCoordinate.x + 1.0, cellCoordinate.y);
    float topLeft = thrustHash2D(cellCoordinate.x, cellCoordinate.y + 1.0);
    float topRight = thrustHash2D(cellCoordinate.x + 1.0, cellCoordinate.y + 1.0);
    // smoothstep written out
    vec2 blendWeights =cellFrac * cellFrac * (3.0 - 2.0 * cellFrac);
    return mix(mix(bottomLeft, topLeft, blendWeights.y), mix(bottomRight, topRight, blendWeights.y), blendWeights.x);
}
