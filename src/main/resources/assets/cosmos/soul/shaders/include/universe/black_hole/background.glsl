#ifndef COSMOS_BLACK_HOLE_BACKGROUND
#define COSMOS_BLACK_HOLE_BACKGROUND

#include "cosmos:common/constants"

uniform sampler2D Diffuse;
uniform float Fov;
uniform float AspectRatio;
uniform mat4 ModelViewMat;

vec4 sampleBackground(vec3 worldDirection) {
    vec3 viewSpaceDirection = mat3(ModelViewMat) * worldDirection;
    viewSpaceDirection /= viewSpaceDirection.z;

    // fov is in degrees, /360*PI is the half angle in radians
    float tanHalfFov = tan(Fov / 360. * PI);

    vec2 uv = vec2(
    viewSpaceDirection.x / tanHalfFov / AspectRatio,
    viewSpaceDirection.y / tanHalfFov
    );

    float edgeDist = max(abs(uv.x), abs(uv.y));
    // outside the screen square uv gets pulled back in by edgeDist^3
    if (edgeDist > 1.) uv /= edgeDist * edgeDist * edgeDist;

    uv = uv * 0.5 + 0.5;

    return texture(Diffuse,1.0 - uv);
}

#endif