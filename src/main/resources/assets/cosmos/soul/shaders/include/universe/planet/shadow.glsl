#ifndef COSMOS_PLANET_SHADOW
#define COSMOS_PLANET_SHADOW

const float PLANET_RADIUS = 0.5;
const float SHADOW_INTENSITY = 0.2;
const float SHADOW_PENUMBRA= 0.1;

float calculatePlanetShadowSoft(vec3 worldFragPos, vec3 lightPosition, mat4 planetInvModel, float pixelWorld, float shadowIntensity) {
    vec3 toLight = lightPosition - worldFragPos;
    float distanceToLight = max(length(toLight), 1e-6);
    vec3 lightDir = toLight / distanceToLight;

    vec3 localRayOrigin = vec3(planetInvModel * vec4(worldFragPos, 1.0));
    vec3 rawLocalDirection = vec3(planetInvModel * vec4(lightDir, 0.0));
    float localScale = length(rawLocalDirection);
    vec3 rayDirection = rawLocalDirection / max(localScale, 1e-20);
    float maxDistance = distanceToLight*localScale;

    float tClosestApproach = dot(localRayOrigin, rayDirection);
    vec3 closestApproachPoint = localRayOrigin - rayDirection * tClosestApproach;
    float missDistanceSquared = dot(closestApproachPoint, closestApproachPoint);
    float missDistance = sqrt(missDistanceSquared);

    float halfChord = sqrt(max(PLANET_RADIUS * PLANET_RADIUS - missDistanceSquared, 0.0));
    float blocked = ((-tClosestApproach + halfChord) >= 0.0 && (-tClosestApproach - halfChord) <= maxDistance) ? 1.0 : 0.0;

    float pixelLocal = pixelWorld * length(planetInvModel[0].xyz);
    float penumbra = max(SHADOW_PENUMBRA, pixelLocal * 2.0);

    float shadowed = (1.0 - smoothstep(PLANET_RADIUS - penumbra, PLANET_RADIUS, missDistance)) * blocked;
    return 1.0 - shadowed * (1.0 - shadowIntensity);
}

float calculatePlanetShadowSoft(vec3 worldFragPos, vec3 lightPosition, mat4 planetInvModel, float pixelWorld) {
    return calculatePlanetShadowSoft(worldFragPos, lightPosition, planetInvModel, pixelWorld, SHADOW_INTENSITY);
}

float calculatePlanetShadowWorld(vec3 worldFragPos, vec3 lightPosition, mat4 planetInvModel) {
    return calculatePlanetShadowSoft(worldFragPos, lightPosition, planetInvModel, 0.0);
}

bool isOccludedByPlanet(vec3 worldFragPos, vec3 cameraPosition, mat4 planetInvModel) {
    vec3 localRayOrigin = vec3(planetInvModel * vec4(worldFragPos, 1.0));
    vec3 rayDirection = vec3(planetInvModel*vec4(cameraPosition, 1.0)) - localRayOrigin;

    float maxDistance = length(rayDirection);
    if (maxDistance < 1e-12) return false;
    rayDirection /= maxDistance;

    float tClosestApproach = dot(localRayOrigin, rayDirection);
    vec3 closestApproachPoint = localRayOrigin - rayDirection * tClosestApproach;
    float halfChordSquared = PLANET_RADIUS * PLANET_RADIUS - dot(closestApproachPoint, closestApproachPoint);
    if (halfChordSquared < 0.0) return false;

    float halfChord = sqrt(halfChordSquared);
    return (-tClosestApproach + halfChord) >= 0.0 && (-tClosestApproach - halfChord) <= maxDistance;
}

#endif