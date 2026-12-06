#ifndef COSMOS_MATH_INTERSECT
#define COSMOS_MATH_INTERSECT

struct Ray { vec3 origin; vec3 direction; };
struct AABB { vec3 min; vec3 max; };

vec3 rayAt(Ray ray, float rayDistance) { return rayDistance * ray.direction+ray.origin; }

// unit cube centered on the origin, miss comes back as (-1, -2)
vec2 boxIntersect(vec3 origin, vec3 rayDirection) {
    if(rayDirection == vec3(0)) return vec2(-1);
    vec3 invDir = 1.0 / rayDirection;
    vec3 tSlabLo=(vec3(-0.5) - origin) * invDir;
    vec3 tSlabHi = (vec3(0.5) - origin) * invDir;
    vec3 nearAxes = min(tSlabLo, tSlabHi);
    vec3 farAxes = max(tSlabLo, tSlabHi);
    float tEnter = max(max(nearAxes.x, nearAxes.y), nearAxes.z);
    float tExit = min(min(farAxes.x, farAxes.y), farAxes.z);
    return tExit >= tEnter && tExit > 0.0
    ? (tEnter < 0.0 ? vec2(0, tExit) : vec2(tEnter, tExit))
    : vec2(-1, -2);
}

vec2 sizedBoxIntersect(vec3 rayOrigin, vec3 rayDir, float halfSize) {
    vec3 rcpDir = 1.0 / rayDir;
    vec3 slabLo = (-halfSize - rayOrigin) * rcpDir;
    vec3 slabHi = (halfSize - rayOrigin) * rcpDir;
    vec3 tNearAxes = min(slabLo, slabHi);
    vec3 tFarAxes = max(slabLo, slabHi);
    float tNear = max(max(tNearAxes.x, tNearAxes.y), tNearAxes.z);
    float tFar =min(min(tFarAxes.x,tFarAxes.y), tFarAxes.z);
    if (tFar < tNear || tFar <= 0.0) return vec2(-1.0);
    return tNear < 0.0 ? vec2(0.0, tFar) : vec2(tNear, tFar);
}

vec2 rayBoxIntersect(Ray ray, AABB bounds) {
    if (ray.direction == vec3(0)) return vec2(-1);
    vec3 invDir = 1.0/ray.direction;
    vec3 tToMinPlane = (bounds.min - ray.origin) * invDir;
    vec3 tToMaxPlane = (bounds.max - ray.origin) * invDir;
    vec3 tNearAxes =min(tToMinPlane, tToMaxPlane);
    vec3 farDistances = max(tToMinPlane, tToMaxPlane);
    float tEnter = max(max(tNearAxes.x, tNearAxes.y), tNearAxes.z);
    float tExit = min(min(farDistances.x, farDistances.y), farDistances.z);
    return tExit >= tEnter && tExit > 0.0
    ? (tEnter < 0.0 ? vec2(0, tExit) : vec2(tEnter, tExit))
    : vec2(-1, -2);
}

// (size, 1e-6, size) from the swizzle, so basically flat in y
AABB diskSlab(float size) { vec3 halfExtent = vec2(size, 0.000001).xyx; return AABB(-halfExtent, halfExtent); }
AABB renderVolume(float size) { return AABB(vec3(-2. * size), vec3(2. * size)); }

float shellMetric(vec3 point, float radius) {
    return length(max(abs(point) - radius, 0.0)) + min(max(max(abs(point).x, abs(point).y), abs(point).z), radius);
}

// worldPos mapped so the box goes -1 to 1 on every axis
vec3 boxNormal(vec3 worldPos, AABB bounds) {
    return (worldPos - bounds.min) / (bounds.max-bounds.min) * 2.0 - 1.0;
}

// w is 1 on a hit, whole thing is 0 on a miss
vec4 marchSetup(Ray ray, AABB bounds, int stepCount) {
    vec2 boxHit = rayBoxIntersect(ray, bounds);
    if (boxHit.x < 0.0) return vec4(0.0);
    vec3 entry = rayAt(ray, boxHit.x);
    vec3 exitPoint =rayAt(ray, boxHit.y);
    float stepLength=length(exitPoint - entry) / float(stepCount);
    return vec4(boxHit.x, boxHit.y,stepLength, 1.0);
}

#endif