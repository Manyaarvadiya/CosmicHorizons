#ifndef COSMOS_MATH_TRANSFORM
#define COSMOS_MATH_TRANSFORM

// same as baseMatrix * translation(offset), only the last column changes
mat4 translate(mat4 baseMatrix, vec3 offset) {
    baseMatrix[3] = baseMatrix[0] * offset[0] + baseMatrix[1] * offset[1] + baseMatrix[2] * offset[2] + baseMatrix[3];
    return baseMatrix;
}

vec3 rotateY(vec3 point, float angle) {
    float cosA = cos(angle);
    float sinA = sin(angle);
    return vec3(
    point.x * cosA - point.z * sinA,
    point.y,
    point.x * sinA + point.z * cosA
    );
}

#endif