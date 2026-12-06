#version 330 core
#include "cosmos:common/targets"
#include "cosmos:universe/planet/ring/particle/varying"
uniform sampler2D Albedo;

uniform float AmbientStrength;

uniform vec3 LightPositionView;
uniform vec3 LightColor;

// no gl_FragDepth any more. writing it switched the early depth test off, so every quad that was behind another one still ran the whole cube
// trace. the quad sits at the front of the cube sphere, that is the depth it keeps now
const float PARTICLE_BLOOM_STRENGTH = 0.09;
// same curve as the flat disc uses for the planet shadow, so a particle in the shadow is as dark as the disc behind it
const float SHADOW_DARKEN_POWER = 1.6;
// the lit side of a cube is up to 1 + 2 * (1 - floor) times brigther than the dark side. the wrapped term below averages
// 0.5 over random orientations, so the average over all cubes is exactly 1 and the cloud is as bright as the flat disc
const float SHADE_FLOOR = 0.45;
const float SHADE_STRENGTH = 0.45;
const float FLAT_SHADE_STRENGTH = 0.3;

// detail under this (and over 0) is a textured billboard, one texture read and no cube trace, keep in sync with particle.vsh
const float TEXTURED_DETAIL_MAX = 0.05;

float safeDir(float axisComponent) {
    return abs(axisComponent) < 1e-6 ? 1e-6 : axisComponent;
}

void main() {
    // small particles (under about 2 px) do not need the ray traced cube, a flat square with the mean colour looks the same and costs a fraction
    if (io.detail <= 0.0) {
        // the colour is done in particle.vsh (flatColor), this branch is just a write now
        // vec4 meanAlbedo = textureLod(Albedo, vec2(1.0 / 6.0, 0.25), 3.0);
        // if(meanAlbedo.a < 0.3) discard;
        // one side of the square is lit and the other dark (mean 1 over the quad, so the cloud keeps its brightness), it was one flat colour
        float flatShade = 1.0 + FLAT_SHADE_STRENGTH * dot(io.corner, io.flatLightDir);
        fragColor = vec4(io.flatColor * flatShade, 1.0);
        fragBloom = vec4(0.0, 0.0, 0.0, 1.0);
        return;
    }
    float cornerFootprint = max(length(dFdx(io.corner)), length(dFdy(io.corner)));
    if (io.detail < TEXTURED_DETAIL_MAX) {
        vec2 billboardUV = io.corner * io.uvScale + 0.5;
        if (billboardUV.x < 0.0 || billboardUV.y < 0.0 || billboardUV.x > 1.0 || billboardUV.y > 1.0) discard;
        int billboardTile = min(int(io.faceTile + 0.5), 5);
        vec2 billboardAtlasUV = (clamp(billboardUV, 0.002, 0.998) + vec2(float(billboardTile % 3), float(billboardTile / 3))) / vec2(3.0, 2.0);
        float billboardGrad = cornerFootprint * io.uvScale;
        vec4 billboardAlbedo = textureGrad(Albedo, billboardAtlasUV, vec2(billboardGrad / 3.0, 0.0), vec2(0.0, billboardGrad / 2.0));
        if (billboardAlbedo.a < 0.5) discard;
        float billboardShade = 1.0 + FLAT_SHADE_STRENGTH * dot(io.corner, io.flatLightDir);
        fragColor = vec4(LightColor * (AmbientStrength + 1.0) * io.shadow * billboardAlbedo.rgb * io.tint * billboardShade, 1.0);
        fragBloom = vec4(0.0, 0.0, 0.0, 1.0);
        return;
    }
    vec3 viewDir = normalize(io.fragpos);
    mat3 invCube = mat3(io.invX, io.invY, io.invZ);
    // ray goes into the cubes local space, there the cube is -0.5..0.5 around localCenter
    vec3 localDir = invCube * viewDir;
    localDir = vec3(safeDir(localDir.x), safeDir(localDir.y), safeDir(localDir.z));
    vec3 localCenter = invCube * io.center;

    vec3 inverseLocalDir = 1.0/localDir;
    vec3 tSlabLo = (localCenter-0.5) * inverseLocalDir;
    vec3 tSlabHi = (localCenter + 0.5) * inverseLocalDir;
    vec3 tNearAxes = min(tSlabLo, tSlabHi);
    vec3 tFarAxes =max(tSlabLo, tSlabHi);
    float enterDistance = max(max(tNearAxes.x, tNearAxes.y),tNearAxes.z);
    float exitDistance = min(min(tFarAxes.x, tFarAxes.y), tFarAxes.z);
    if (enterDistance > exitDistance || exitDistance <= 0.0) discard;

    float hitDistance=max(enterDistance, 0.0);
    vec3 hitPoint = viewDir*hitDistance;
    vec3 localHit = localDir*hitDistance - localCenter;

    int hitAxis = (tNearAxes.x >= tNearAxes.y && tNearAxes.x >= tNearAxes.z) ? 0 : (tNearAxes.y >= tNearAxes.z ? 1 : 2);
    float hitOnAxis = hitAxis == 0 ? localHit.x : (hitAxis == 1 ? localHit.y : localHit.z);
    bool onNegSide = hitOnAxis < 0.0;

    // faceBase picks the axis pair in the 3x2 atlas, +1 for the negative side
    vec2 cubeFaceUV;
    int faceBase;
    if (hitAxis == 2) {
        cubeFaceUV = vec2(localHit.x, localHit.y) + 0.5;
        faceBase = 0;
    } else if (hitAxis == 0) {
        cubeFaceUV = vec2(0.5 - localHit.z, localHit.y+0.5);
        faceBase=2;
    } else {
        cubeFaceUV =vec2(localHit.x + 0.5, 0.5 - localHit.z);
        faceBase=4;
    }
    if (onNegSide) cubeFaceUV.x = 1.0 - cubeFaceUV.x;
    int atlasTile = faceBase + (onNegSide ? 1 : 0);

    vec2 atlasUV = (clamp(cubeFaceUV, 0.002,0.998) + vec2(float(atlasTile % 3), float(atlasTile / 3))) / vec2(3.0, 2.0);
    // gradients from the corner footprint, /3 and /2 for the atlas cell size
    float texelGrad = cornerFootprint * io.uvScale;
    vec4 albedo=textureGrad(Albedo, atlasUV, vec2(texelGrad / 3.0, 0.0), vec2(0.0, texelGrad / 2.0));
    if (albedo.a < 0.5) discard;

    vec3 normal = normalize(hitPoint - io.center);
    vec3 lightDir = normalize(LightPositionView - hitPoint);

    // half lambert wrap, the dark side of a cube still gets some light (the old max(dot, 0) averaged 0.25 and made every
    // particle a black speck on top of the bright disc)
    float wrapped = clamp(dot(normal, lightDir) * 0.5 + 0.5, 0.0, 1.0);
    float cubeShade = SHADE_FLOOR + 2.0 * (1.0 - SHADE_FLOOR) * wrapped;
    cubeShade = mix(1.0, cubeShade, SHADE_STRENGTH);
    cubeShade = mix(1.0, cubeShade, io.detail);
    float shadowPow = io.shadow;

    vec3 litColor = LightColor * (AmbientStrength + cubeShade) * shadowPow * albedo.rgb * io.tint;

    fragColor = vec4(litColor,1.0);
    fragBloom = vec4(litColor * max(cubeShade - 1.0, 0.0) * PARTICLE_BLOOM_STRENGTH, 1.0);
}
