#ifndef COSMOS_MATH_ROUNDED_CUBE
#define COSMOS_MATH_ROUNDED_CUBE

float roundedCubeSolveLocalVertex(vec3 rayOrigin, vec3 rayDirection, float halfSize, float tProbe, float clampLo, float clampHi) {
    vec3 probePos = rayOrigin + tProbe * rayDirection;
    vec3 absProbe = abs(probePos);
    vec3 activeMask = step(vec3(halfSize), absProbe);
    vec3 probeSigns = sign(probePos);
    float denomSum = dot(activeMask, rayDirection * rayDirection);
    float tSolved = denomSum > 1e-9 ? -dot(activeMask, rayDirection*(rayOrigin-probeSigns * halfSize)) / denomSum : tProbe;
    return clamp(tSolved,clampLo, clampHi);
}


float roundedCubeHalfDprimeAt(vec3 rayOrigin, vec3 rayDirection, float halfSize, float rayDistance) {
    vec3 hitPos = rayOrigin + rayDistance * rayDirection;
    vec3 absHit=abs(hitPos);
    vec3 activeMask = step(vec3(halfSize), absHit);
    return dot(activeMask, rayDirection * sign(hitPos) * (absHit - vec3(halfSize)));
}

float roundedCubeDist(vec3 rayOrigin, vec3 rayDirection, float halfSize, float cornerRadius){
    float hInner = halfSize - cornerRadius;

    vec3 safeDir = vec3(
    abs(rayDirection.x) > 1e-6 ? rayDirection.x : 1e-6,
    abs(rayDirection.y) > 1e-6 ? rayDirection.y : 1e-6,
    abs(rayDirection.z) > 1e-6 ? rayDirection.z : 1e-6
    );
    vec3 invSafeDir = 1.0 / safeDir;
    vec3 boxPointLow=(-vec3(hInner) - rayOrigin) * invSafeDir;
    vec3 boxPointHigh = (vec3(hInner) - rayOrigin) * invSafeDir;
    // where the ray crosses each of the 6 inner box planes
    float b0 = min(boxPointLow.x, boxPointHigh.x);
    float b1 = max(boxPointLow.x, boxPointHigh.x);
    float b2 = min(boxPointLow.y, boxPointHigh.y);
    float b3 = max(boxPointLow.y, boxPointHigh.y);
    float b4 = min(boxPointLow.z, boxPointHigh.z);
    float b5 = max(boxPointLow.z, boxPointHigh.z);
    // sorting network, b0..b5 end up ascending
    float bubble;
    bubble=min(b0,b5); b5=max(b0,b5); b0=bubble;
    bubble=min(b1,b3); b3=max(b1,b3); b1=bubble;
    bubble=min(b2,b4); b4=max(b2,b4); b2=bubble;
    bubble=min(b1,b2); b2=max(b1,b2); b1=bubble;
    bubble=min(b3,b4); b4=max(b3,b4); b3=bubble;
    bubble=min(b0,b3); b3=max(b0,b3); b0=bubble;
    bubble=min(b2,b5); b5=max(b2,b5); b2=bubble;
    bubble=min(b0,b1); b1=max(b0,b1); b0=bubble;
    bubble=min(b2,b3); b3=max(b2,b3); b2=bubble;
    bubble=min(b4,b5); b5=max(b4,b5); b4=bubble;
    bubble=min(b1,b2); b2=max(b1,b2); b1=bubble;
    bubble=min(b3,b4); b4=max(b3,b4); b3=bubble;

    float halfDeriv0 = roundedCubeHalfDprimeAt(rayOrigin, rayDirection, hInner, b0);
    float halfDeriv1 = roundedCubeHalfDprimeAt(rayOrigin, rayDirection, hInner, b1);
    float halfDeriv2 = roundedCubeHalfDprimeAt(rayOrigin, rayDirection, hInner, b2);
    float halfDeriv3 = roundedCubeHalfDprimeAt(rayOrigin, rayDirection,hInner, b3);
    float halfDeriv4 = roundedCubeHalfDprimeAt(rayOrigin, rayDirection, hInner, b4);
    float halfDeriv5 = roundedCubeHalfDprimeAt(rayOrigin, rayDirection, hInner, b5);

    // closest point is in the gap where the half derivative goes from - to +
    bool inGap45 = (halfDeriv4 <= 0.0 && halfDeriv5 >= 0.0);
    bool inGap34 = (halfDeriv3 <= 0.0 && halfDeriv4 >= 0.0);
    bool inGap23=(halfDeriv2 <= 0.0 && halfDeriv3 >= 0.0);
    bool inGap12 = (halfDeriv1 <= 0.0 && halfDeriv2 >= 0.0);
    bool inGap01 = (halfDeriv0 <= 0.0 && halfDeriv1 >= 0.0);
    bool beforeB0 = (halfDeriv0 >= 0.0);

    float gapLo = b5;
    float gapHi = b5;
    gapLo = inGap45 ? b4 : gapLo; gapHi = inGap45 ? b5 : gapHi;
    gapLo = inGap34 ? b3 : gapLo; gapHi = inGap34 ? b4 : gapHi;
    gapLo = inGap23 ? b2 : gapLo; gapHi = inGap23 ? b3 : gapHi;
    gapLo = inGap12 ? b1 : gapLo; gapHi = inGap12 ? b2 : gapHi;
    gapLo = inGap01 ? b0 : gapLo; gapHi = inGap01 ? b1 : gapHi;

    // stands in for infinity when the probe has no gap to sit in
    const float UNBOUND = 1e30;
    bool unbounded = beforeB0 || !(inGap45 || inGap34 || inGap23 || inGap12 || inGap01);
    float tProbe =beforeB0 ? (b0 - 1.0) : (unbounded ? (b5 + 1.0) : 0.5 * (gapLo + gapHi));
    float clampLo = unbounded ? -UNBOUND : gapLo;
    float clampHi = unbounded ? UNBOUND : gapHi;

    float tStar = max(roundedCubeSolveLocalVertex(rayOrigin, rayDirection, hInner, tProbe, clampLo, clampHi),0.0);

    vec3 closestPos = rayOrigin + tStar * rayDirection;
    return length(max(abs(closestPos) - hInner, 0.0)) - cornerRadius;
}

#endif
