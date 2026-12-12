#ifndef COSMOS_COMPAT_DH
#define COSMOS_COMPAT_DH

// the dh depth texture is not always the size of the screen, so it is read by texel and not by uv
float readDhDepth(sampler2D dhDepthTex, vec2 uv) {
    ivec2 size = textureSize(dhDepthTex, 0);
    ivec2 texel = clamp(ivec2(uv * vec2(size)), ivec2(0), size - ivec2(1));
    return texelFetch(dhDepthTex, texel, 0).r;
}

// true when dh drew something on this pixel. with reverse z an empty pixel is 0 instead of 1
bool dhDrewPixel(float dhDepth, int reverseZ) {
    return reverseZ != 0 ? (dhDepth > 0.0) : (dhDepth < 1.0);
}

// vector from the eye to the dh surface on this pixel. returns false if the matrix gives no usable w, the vector is zero then
bool dhEyeToSurface(mat4 screenToEyeMatrix, vec2 screenXY, float dhDepth, int zeroToOne, out vec3 eyeToSurface) {
    // zero to one depth already is the ndc z, the gl default range goes -1 to 1 and needs the remap
    float ndcZ = zeroToOne != 0 ? dhDepth : (dhDepth * 2.0 - 1.0);
    vec4 surface = screenToEyeMatrix * vec4(screenXY, ndcZ, 1.0);
    eyeToSurface = abs(surface.w) > 1e-6 ? surface.xyz / surface.w : vec3(0.0);
    return abs(surface.w) > 1e-6;
}

// from orbit the flat lod tiles stick out past the curve of the planet. this is 1 for lod pixels that sit on the planet
// and 0 for the ones past the horizon, multiply it in to hide those. horizonDirectionY is the y of the horizon direction
// (straight down = -1) and hideAmount blends the whole thing in, 0 on the ground up to 1 in orbit.
// callers check their own minimum hideAmount before calling, it is not the same in all of them
float dhHorizonVisibility(vec3 eyeToSurface, float horizonDirectionY, float hideAmount) {
    float distanceToSurface = length(eyeToSurface);
    if (distanceToSurface <= 1e-4) return 1.0;
    float surfaceDirectionY = eyeToSurface.y / distanceToSurface;
    // the edge gets wider the stronger the effect is
    float softEdge = mix(0.08, 0.16, hideAmount);
    // fully hidden from 0.015 under the horizon already
    float onPlanetSide = 1.0 - smoothstep(horizonDirectionY - softEdge, horizonDirectionY - 0.015, surfaceDirectionY);
    return mix(1.0, onPlanetSide, hideAmount);
}

#endif
