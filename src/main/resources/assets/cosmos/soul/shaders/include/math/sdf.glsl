#ifndef COSMOS_MATH_SDF
#define COSMOS_MATH_SDF

float roundBoxSDF(vec3 point, float squeeze){
    // half width is (1 - 8.5 * squeeze) / 2, so squeeze 0 is the full unit cube
    float squeezeScale = 8.5;
    float halfPart = (1.0 - squeezeScale * squeeze) / 2.0;
    vec3 outside=max(abs(point) - halfPart, 0.0);
    float insideDist=halfPart - max(abs(point.x), max(abs(point.y), abs(point.z)));
    return length(outside) + halfPart - max(insideDist, 0.0);
}

// 4 squarings = p^16, then 16th root
float super16ellipsoidSDF(vec3 point) {
    point *= point;
    point *= point;
    point *= point;
    point *= point;
    return pow(point.x + point.y + point.z, 1. / 16.);
}
// same idea in 2d, normalize first so only the length is scaled back after (5 squarings = ^32)
float super32ellipsoidSDF(vec2 point2D) {
    float origLen = length(point2D);
    point2D /= origLen;
    point2D *= point2D;
    point2D *= point2D;
    point2D *= point2D;
    point2D *= point2D;
    point2D *= point2D;
    float rootDist = pow(point2D.x + point2D.y, 1.0 / 32.0);
    return rootDist*origLen;
}

#endif