#version 330 core
#define STAGE_VERTEX
#include "cosmos:universe/planet/shadow"
#include "cosmos:universe/planet/ring/particle/varying"
#include "cosmos:universe/planet/ring/lod"
#include "cosmos:math/sdf"
#define SHADOW_PROVOKING_VERTEX_ONLY 1

in vec3 Position;
in vec2 UV;

uniform sampler2D Ring;
uniform sampler2D Albedo;
uniform mat4 ModelMat;
uniform mat4 ViewMat;
uniform mat4 ProjMat;
uniform mat4 LocalViewMat;
uniform mat4 PlanetInvModelMat;

uniform vec3 RingPresets[96];

uniform vec3 LightPosition;
uniform vec3 LightPositionView;
uniform vec3 LightColor;
uniform float AmbientStrength;
uniform vec3 CameraLocal;
// x camera angle around the ring (0..1 lap), y drift angle in radians, z presence
uniform vec3 OrbitState;
// one orbit phase per radial bucket, the inner buckets run faster
uniform float ShearPhases[32];

// per tier: radial cells, tangent cells, radial window, tangent window
uniform vec4 TierGrid[RING_TIERS];
// per tier: reach, first instance, edge scale, tiles radially (1 or 0)
uniform vec4 TierInfo[RING_TIERS];
uniform float InstanceBase;

uniform float InScale;
uniform float OutScale;
uniform float RingHeight;
uniform float CubeSize;

// xyz outside clip space so the quad gets dropped
const vec4 CULLED=vec4(2.0, 2.0, 2.0, 1.0);
const uint PRESET_COUNT = 32u;
const float TWO_PI = 6.28318530718;
// same as the disc fragment shader and particle.fsh
const float SHADOW_DARKEN_POWER = 1.6;

const float LIGHT_PX_MIN = 0.014;
const float LIGHT_PX_FULL = 0.060;
// detail under this (and over 0) is a textured billboard, no cube trace. it is the narrow band between the flat squares (edge under 0.014) and
// the cubes (edge over about 0.020). keep in sync with particle.fsh
const float TEXTURED_DETAIL_MAX = 0.05;
// a flat particle fills its whole quad, a cube about 0.65 of it on average, so the flat quad is shrunk to the same area (0.8 squared)
const float FLAT_QUAD_SHRINK = 0.8;

// how far a particle wanders around its spot, in widths of the biggest edge of its tier
// const float TIER_DRIFT[RING_TIERS] = float[RING_TIERS](5.0, 3.0, 1.0, 0.0, 0.0);
// const float TIER_DRIFT[RING_TIERS] = float[RING_TIERS](5.0, 3.0, 1.0, 5.0, 0.0, 3.0, 0.0, 1.0, 0.0, 0.0);
// ten dense classes, the dust wanders the most and the chunks hold still
// const float TIER_DRIFT[RING_TIERS] = float[RING_TIERS](5.0, 4.5, 3.5, 2.5, 1.5, 1.0, 0.0, 0.0, 0.0, 0.0);
// const float TIER_DRIFT[RING_TIERS] = float[RING_TIERS](3.0, 2.0, 1.0);
// the wobble was +-3 edges, so dust crossed through each other. now a slow small sway
// 4 tiers, the size 16 dust sways the most
const float TIER_DRIFT[RING_TIERS] = float[RING_TIERS](0.6, 0.5, 0.4, 0.3, 0.2);

// integer hash, looks like lowbias32
uint hash32(uint bits) {
    bits ^= bits >> 16;
    bits *= 0x7feb352du;
    bits ^= bits >> 15;
    bits *= 0x846ca68bu;
    bits ^= bits >> 16;
    return bits;
}


// adds the golden ratio constant, then hashes
uint nxt(inout uint rngState) {
    rngState += 0x9e3779b9u;
    return hash32(rngState);
}

float rnd(inout uint rngState) {
    return float(nxt(rngState) >> 8) * (1.0 / 16777216.0);
}

// the disc is a superellipse (power 32, super32ellipsoidSDF) and not a square, its corners are cut by 2^(-1/32) = 2.2 percent. a point on the square
// outline is pulled in along its own ray until it sits on the superellipse with the same radius, so the particles go round the corner the way the disc does
vec2 squareToSuperellipse(vec2 outlinePoint) {
    vec2 absPoint = abs(outlinePoint);
    return outlinePoint * (max(absPoint.x, absPoint.y) / max(super32ellipsoidSDF(outlinePoint), 1e-6));
}

// walks the outline of a square with half size radius, lapFraction 0..1 is one lap
vec2 squarePos(float lapFraction, float radius) {
    float lapPos = fract(lapFraction) * 8.0;
    vec2 outlinePoint;
    if (lapPos < 2.0) outlinePoint = vec2(lapPos - 1.0, 1.0);
    else if (lapPos < 4.0) outlinePoint = vec2(1.0, 3.0 - lapPos);
    else if (lapPos < 6.0) outlinePoint=vec2(5.0 - lapPos, -1.0);
    else outlinePoint=vec2(-1.0, lapPos - 7.0);
    return outlinePoint * radius;
}
void main() {
    uint ringInstanceId = uint(gl_InstanceID) + uint(InstanceBase);
    int tier = 0;
    for (int t = 1; t < RING_TIERS; t++) {
        if (float(ringInstanceId) >= TierInfo[t].y) tier = t;
    }
    vec4 tierGrid = TierGrid[tier];
    vec4 tierInfo = TierInfo[tier];
    float tierReach = tierInfo.x;
    float edgeScale = tierInfo.z;
    float tilesRadially = tierInfo.w;
    bool bigOnly = TIER_BIG[tier];
    uint groupLocalId = ringInstanceId - uint(tierInfo.y);
    uint radialCells = max(uint(tierGrid.x), 1u);
    float tangentCells = max(tierGrid.y, 1.0);
    float radialWindow = tierGrid.z;
    float tangentWindow = tierGrid.w;
    // a tier with weight 0 is planned as 2 instances, they would be two lone dots for nothing
    if (tierGrid.x * tierGrid.y < 2.5) {
        gl_Position = CULLED;
        return;
    }

    uint rngState = hash32(ringInstanceId ^ 0x68e31da4u);
    float jitterRadial = rnd(rngState);
    float jitterTangent = rnd(rngState);
    float jitterY = rnd(rngState);
    float jitterDist = rnd(rngState);
    float jitterY2 = rnd(rngState);
    float jitterHalo = rnd(rngState);
    float jitterHaloY = rnd(rngState);
    uint driftSeed = nxt(rngState);
    float innerHalfSize = InScale * 0.5;
    float outerHalfSize = OutScale * 0.5;
    // camera radius on the same superellipse the disc uses (it was the square radius, 2 percent off in the corners)
    // float camRadius = max(abs(CameraLocal.x), abs(CameraLocal.z));
    float camRadius = dot(CameraLocal.xz, CameraLocal.xz) > 1e-8 ? super32ellipsoidSDF(CameraLocal.xz) : 0.0;

    float radiusBase = (float(groupLocalId % radialCells) + 0.28 + 0.44 * jitterRadial) * (radialWindow / float(radialCells));
    float copyShift = tilesRadially > 0.5 ? floor((camRadius - innerHalfSize - radiusBase) / radialWindow + 0.5) : 0.0;
    float ringRadius = innerHalfSize + radiusBase + copyShift * radialWindow;
    if (ringRadius < innerHalfSize || ringRadius > outerHalfSize || abs(ringRadius - camRadius) * RING_HORIZONTAL_STRETCH > tierReach) {
        gl_Position=CULLED;
        return;
    }

    float ringRadiusFraction = (ringRadius - innerHalfSize) / max(outerHalfSize - innerHalfSize, 1e-6);
    int shearBucket = int(clamp(ringRadiusFraction, 0.0, 0.9999) * float(SHEAR_BUCKETS));
    float bucketPhase = ShearPhases[shearBucket];
    float orbitOffset = fract(bucketPhase - OrbitState.x);

    // perimeter of the square ring
    float perimeter=8.0 * ringRadius;
    float segmentCount = max(1.0, floor(perimeter / tangentWindow + 0.5));
    float windowHalf = 0.5 * perimeter / segmentCount;
    float tangentFrac = (float(groupLocalId / radialCells) + 0.28+0.44 * jitterTangent) / tangentCells;
    float orbitPhase=tangentFrac / segmentCount + orbitOffset;
    float nearestSeg = floor(orbitPhase * segmentCount + 0.5);
    float arcDistance = abs(orbitPhase - nearestSeg / segmentCount) * perimeter;

    // vec2 ringPos = squarePos((tangentFrac - nearestSeg) / segmentCount + bucketPhase, ringRadius);
    vec2 ringPos = squareToSuperellipse(squarePos((tangentFrac - nearestSeg) / segmentCount + bucketPhase, ringRadius));
    // two draws added up so most of them sit near the middle of the slab and fewer at the top and bottom
    float slabY = ((jitterY + jitterY2) - 1.0) * RingHeight * 0.5;
    // HALO_WEIGHT of the dust is not in the slab at all, it sits in a soft cosine bell that reaches HALO_REACH slabs up and down
    // (inverse of the bell cdf), so there is no height where the dust stops dead
    // float haloY = (2.0 * HALO_REACH * RingHeight / (0.5 * TWO_PI)) * asin(clamp(2.0 * jitterHaloY - 1.0, -1.0, 1.0));
    // float cubeY = jitterHalo < HALO_WEIGHT ? haloY : coreY;
    // only the 6 percent in the bell pay for the asin
    float particleY = slabY;
    bool isHaloDust = jitterHalo < HALO_WEIGHT;
    if (isHaloDust) {
        particleY = (2.0 * HALO_REACH * RingHeight / (0.5 * TWO_PI)) * asin(clamp(2.0 * jitterHaloY - 1.0, -1.0, 1.0));
    }

    float tierEdge = CubeSize * edgeScale * 0.05;
    float thinRand = float(hash32(ringInstanceId * 747796405u + 2891336453u) >> 8) * (1.0 / 16777216.0);
    vec2 restOffsetXZ = ringPos - CameraLocal.xz;
    if (ringStretchedDist(restOffsetXZ, particleY - CameraLocal.y) * 0.97 > tierReach + 1.8 * TIER_DRIFT[tier] * tierEdge) {
        gl_Position = CULLED;
        return;
    }

    // cheap frustum cull on the spot itself, before the drift (3 sins) and everything after it. the margin covers the largest wander of the tier
    // and the size of the cube, so what this drops is exactly what the exact cull below would drop (3/4 of the instances are outside the view)
    // instances that the far thinning (PX_FLOOR) will drop anyway are dropped here, before the drift sins and the matrix work. the distance is
    // taken a bit short on purpose (and the drift subtracted) so it only drops what the exact test further down drops too
    {
        float earlyDist = max(ringStretchedDist(restOffsetXZ, particleY - CameraLocal.y) * 0.9 - 1.8 * TIER_DRIFT[tier] * tierEdge, 1e-3);
        float earlyEdgeNdc = CubeSize * edgeScale * PARTICLE_SHAPE_EDGE * ProjMat[1][1] / earlyDist;
        if (ringKeepScale(ringKeepProbability(earlyEdgeNdc), thinRand) <= 0.01) {
            gl_Position = CULLED;
            return;
        }
    }
    {
        float earlyMargin = max(CubeSize * 0.05, tierEdge) + 1.8 * TIER_DRIFT[tier] * tierEdge;
        vec4 earlyView = ViewMat * vec4(mat3(ModelMat) * vec3(restOffsetXZ.x, particleY - CameraLocal.y, restOffsetXZ.y), 1.0);
        vec4 earlyClip = ProjMat * earlyView;
        if (earlyView.z > earlyMargin
        || abs(earlyClip.x) > earlyClip.w + earlyMargin * ProjMat[0][0]
        || abs(earlyClip.y) > earlyClip.w + earlyMargin * ProjMat[1][1]) {
            gl_Position = CULLED;
            return;
        }
    }

    // slow wander around the spot, integer multiples of one angle so the loop is seamless
    // the two static fades (window edge along the arc, ring edge) are exactly 0 here, fadeAmount <= 0 culled these further down
    if (arcDistance >= windowHalf || min(ringRadius - innerHalfSize, outerHalfSize - ringRadius) <= 0.0) {
        gl_Position = CULLED;
        return;
    }
    vec4 ringTex = textureLod(Ring, vec2(clamp(ringRadiusFraction, 0.0, 1.0), 0.5), 0.0);
    // blend between the two alpha gates, more of the strict one when the whole ring texture is opaque
    float patternRand = float(hash32(ringInstanceId * 2654435761u + 0x85ebca6bu) >> 8) * (1.0 / 16777216.0);
    float ringStrictness = ringParticleStrictness(ringMeanAlphaFromMip(Ring));
    float ringGate = ringParticleGateThinned(ringTex.a, ringStrictness, patternRand);
    if (ringGate <= 0.01) {
        gl_Position = CULLED;
        return;
    }

    // vec3 driftMultiplier = vec3(1.0 + float(driftSeed % 3u), 1.0 + float((driftSeed >> 4) % 3u), 1.0 + float((driftSeed >> 8) % 3u));
    vec3 driftMultiplier = vec3(1.0);
    vec3 driftOffset = vec3(float((driftSeed >> 12) & 255u), float((driftSeed >> 20) & 255u), float((driftSeed >> 2) & 255u)) * (TWO_PI / 256.0);
    vec3 drift = TIER_DRIFT[tier] * tierEdge * sin(driftMultiplier * OrbitState.y + driftOffset);

    vec2 driftedOffsetXZ = ringPos + drift.xz - CameraLocal.xz;
    float cameraHeightOffset = particleY + drift.y - CameraLocal.y;

    float stretchedDist = ringStretchedDist(driftedOffsetXZ, cameraHeightOffset) * (0.97 + 0.06 * jitterDist);

    float fadeAmount = tierWindowFade(stretchedDist, tierReach, bigOnly);

    fadeAmount *= 1.0 - smoothstep(0.85, 1.0, arcDistance / windowHalf);
    fadeAmount *= smoothstep(0.0, max(CubeSize * 0.1, 1e-4), min(ringRadius - innerHalfSize, outerHalfSize - ringRadius));

    if (fadeAmount <= 0.0) {
        gl_Position = CULLED;
        return;
    }

    vec3 localCenter=vec3(driftedOffsetXZ.x, cameraHeightOffset, driftedOffsetXZ.y);
    vec3 cameraRelativeCenter = mat3(ModelMat)*localCenter;
    vec4 viewCenter = ViewMat * vec4(cameraRelativeCenter, 1.0);
    vec4 clipCenter=ProjMat * viewCenter;

    float cullMargin = CubeSize * 0.05;
    if (viewCenter.z > cullMargin
    || abs(clipCenter.x) > clipCenter.w + cullMargin * ProjMat[0][0]
    || abs(clipCenter.y) > clipCenter.w + cullMargin * ProjMat[1][1]) {
        gl_Position = CULLED;
        return;
    }

    uint presetIndex;
    if (!bigOnly) {
        presetIndex = nxt(rngState) % PRESET_COUNT;
    } else {
        uint farSlot =nxt(rngState) % 18u;
        presetIndex = (farSlot / 3u)*5u + 2u + (farSlot % 3u);
    }
    vec3 cubeEdgeA = RingPresets[3u * presetIndex];
    vec3 cubeEdgeB = RingPresets[3u * presetIndex + 1u];
    vec3 cubeEdgeC = RingPresets[3u * presetIndex + 2u];
    float shadeJitter = 0.85 + 0.3 * rnd(rngState);
    float jitterPop=rnd(rngState);

    // dust on a faint part of a sparse ring is smaller and there is more of it (ringLooseSize in lod.glsl), the cover stays the same
    float densitySize = ringLooseSize(ringTex.a, ringStrictness);
    // float edgeFull = CubeSize * edgeScale * length(basisA);
    float edgeFull = CubeSize * edgeScale * length(cubeEdgeA) * densitySize;
    float rhoFull = 0.8660254 * edgeFull;
    float centerDist = length(viewCenter.xyz);
    float viewDepth = max(-viewCenter.z, 1e-3);
    float particleScale = fadeAmount;
    particleScale *= clamp((OrbitState.z - 0.7*jitterPop) / 0.3, 0.0, 1.0);
    // the dust that floats above and below the slab is smaller (HALO_SIZE_SCALE in lod.glsl)
    if (isHaloDust) particleScale *= HALO_SIZE_SCALE;
    // thin instead of shrink below PX_FLOOR, see lod.glsl
    // float edgeNdc = edgeFull * ProjMat[1][1] / depth;
    // real distance, not view depth, so thinning does not change when you turn the camera
    float edgeNdc = edgeFull * ProjMat[1][1] / max(centerDist, 1e-3);
    particleScale *= ringKeepScale(ringKeepProbability(edgeNdc), thinRand);
    float floorUp = max(1.0, PX_FLOOR / max(edgeNdc, 1e-6));
    particleScale *= smoothstep(6.9 * rhoFull, 17.3 * rhoFull, centerDist);
    if (particleScale <= 0.01) {
        gl_Position = CULLED;
        return;
    }

    // ringTex and the gate are computed higher up now
    particleScale *= ringGate;
    if (particleScale <= 0.01){
        gl_Position = CULLED;
        return;
    }
    // smoothstep written out
    particleScale = particleScale * particleScale * (3.0 - 2.0 * particleScale);
    mat3 cubeMat = mat3(LocalViewMat) * mat3(cubeEdgeA, cubeEdgeB, cubeEdgeC) * (CubeSize * edgeScale * particleScale * floorUp * densitySize);
    mat3 invCube = transpose(cubeMat) / dot(cubeMat[0], cubeMat[0]);

    vec3 viewCenterPosition = viewCenter.xyz;
    float shrunkRadius = rhoFull * particleScale * floorUp;

    float nearPlaneDist = min(abs(ProjMat[3][2] / (ProjMat[2][2]-1.0)), 0.5);
    if (centerDist - shrunkRadius <= max(nearPlaneDist, 0.05 * shrunkRadius)) {
        gl_Position = CULLED;
        return;
    }

    vec3 toCenter = viewCenterPosition / centerDist;
    vec3 quadUpHint = abs(toCenter.y) < 0.999 ? vec3(0.0, 1.0, 0.0) : vec3(1.0, 0.0, 0.0);
    vec3 quadRight=normalize(cross(quadUpHint, toCenter));
    vec3 quadUp = cross(toCenter, quadRight);
    float nearDist= centerDist - shrunkRadius;

    float quadHalfX = 0.5 * (abs(dot(cubeMat[0], quadRight)) + abs(dot(cubeMat[1], quadRight))+abs(dot(cubeMat[2], quadRight)));
    float quadHalfY = 0.5 * (abs(dot(cubeMat[0], quadUp)) + abs(dot(cubeMat[1], quadUp)) + abs(dot(cubeMat[2], quadUp)));
    float quadHalf = max(quadHalfX, quadHalfY) * 1.04;
    if (smoothstep(LIGHT_PX_MIN, LIGHT_PX_FULL, edgeNdc) <= 0.0) quadHalf *= FLAT_QUAD_SHRINK;
    vec3 quadPos = toCenter * nearDist + (quadRight * Position.x + quadUp * Position.y) * quadHalf;

    float tintLum = dot(ringTex.rgb, vec3(0.299, 0.587, 0.114));
    vec3 tintHue = tintLum > 1e-4 ? ringTex.rgb / tintLum : vec3(1.0);
    float lowAlpha = 1.0 - smoothstep(0.02, 0.15, ringTex.a);
    float tintTarget = max(tintLum, 0.25 * lowAlpha);

    io.fragpos=quadPos;
    io.corner = Position.xy;
    io.center = viewCenterPosition;
    io.invX = invCube[0];
    io.invY = invCube[1];
    io.invZ = invCube[2];
    io.tint = tintHue * tintTarget * shadeJitter;
    io.uvScale = quadHalf*(centerDist / nearDist) / length(cubeMat[0]);
    io.detail = smoothstep(LIGHT_PX_MIN, LIGHT_PX_FULL, edgeNdc);
    io.faceTile = float(hash32(ringInstanceId ^ 0x2f6b1c93u) % 6u);

    float shadow = 1.0;
    #if SHADOW_PROVOKING_VERTEX_ONLY
    if (gl_VertexID >= 2)
    #endif
    {
        shadow = calculatePlanetShadowSoft(cameraRelativeCenter, LightPosition, PlanetInvModelMat, CubeSize * 0.03);
    }
    io.shadow = pow(shadow, SHADOW_DARKEN_POWER);
    // flat particles (see particle.fsh) get their final colour here, one texture read per instance and not per pixel
    io.flatColor = vec3(0.0);
    io.flatLightDir = vec2(0.0);
    if (io.detail <= 0.0) {
        vec4 meanAlbedo = textureLod(Albedo, vec2(1.0 / 6.0, 0.25), 3.0);
        if (meanAlbedo.a < 0.3) {
            gl_Position = CULLED;
            return;
        }
        io.flatColor = LightColor * (AmbientStrength + 1.0) * io.shadow * meanAlbedo.rgb * io.tint;
    }
    if (io.detail < TEXTURED_DETAIL_MAX) {
        vec3 lightDirView = normalize(LightPositionView - viewCenterPosition);
        io.flatLightDir = vec2(dot(lightDirView, quadRight), dot(lightDirView, quadUp));
    }

    gl_Position = ProjMat * vec4(quadPos, 1.0);
}