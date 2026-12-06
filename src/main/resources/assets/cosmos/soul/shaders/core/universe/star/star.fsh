// got rid of sky mrt to use additive blending like jamiscus told
#version 330 core
#ifndef LOD_LEVEL
#define LOD_LEVEL 1
#endif

#include "cosmos:common/targets"
#include "cosmos:common/local_ray"
#include "cosmos:math/rounded_cube"
#ifdef COLOR_TEMPERATURE
#include "cosmos:color/temperature"
#endif

#ifdef COLOR_PRESET
uniform vec3 Rim;
uniform vec3 Core;
uniform vec3 Bloom;
#endif

#ifdef COLOR_TEMPERATURE
uniform float Temperature;
#endif

uniform float Intensity;
uniform float Thickness;

const float STAR_SQUEEZE = 0.06;
const float STAR_SCALE=11.5;
const float STAR_HALF_WIDTH = (1.0 - STAR_SCALE * STAR_SQUEEZE) / 2.0;
const float STAR_CORNER_RADIUS = -0.03;
const float STAR_INNER_HALF = STAR_HALF_WIDTH - STAR_CORNER_RADIUS;
const float STAR_SPHERE_RADIUS = 0.23;

const float STAR_CUTOFF=0.37;
// lod 2 and up uses the cheaper distance to the box edges, below that the rounded cube solve
#if LOD_LEVEL >= 2
float lineBoxDist(vec3 rayOrigin, vec3 rayDirection, float halfSize) {
    vec3 absDirection=abs(rayDirection);
    vec3 support = halfSize * (absDirection.yxx + absDirection.zzy);
    vec3 invPerp = inversesqrt(max(vec3(1.0) - rayDirection * rayDirection, vec3(1e-6)));
    vec3 sepDist = (abs(cross(rayDirection,rayOrigin)) - support) * invPerp;
    float worstSep = max(sepDist.x, max(sepDist.y,sepDist.z));
    if (worstSep <= 0.0) return 0.0;

    // permute axes so the worst separating axis ends up as x
    vec3 originPerm,dirPerm;
    if (sepDist.x >= sepDist.y && sepDist.x >= sepDist.z) { originPerm = rayOrigin; dirPerm = rayDirection; }
    else if(sepDist.y >= sepDist.z) { originPerm = rayOrigin.yzx; dirPerm = rayDirection.yzx; }
    else { originPerm = rayOrigin.zxy; dirPerm=rayDirection.zxy; }

    vec2 perpDir = vec2(-dirPerm.z, dirPerm.y);
    vec2 edgePoint = sign(perpDir * sign(dot(perpDir, originPerm.yz))) * halfSize;
    vec3 toEdge = originPerm-vec3(0.0, edgePoint);
    float alongX = (originPerm.x - dirPerm.x * dot(dirPerm, toEdge)) / max(1.0-dirPerm.x * dirPerm.x, 1e-6);
    vec3 edgeClosest = vec3(clamp(alongX, -halfSize, halfSize), edgePoint);
    return length(cross(dirPerm, edgeClosest - originPerm));
}

float starDist(vec3 rayOrigin, vec3 rayDir) {
    return lineBoxDist(rayOrigin, rayDir,STAR_INNER_HALF) - STAR_CORNER_RADIUS;
}
#else
float starDist(vec3 rayOrigin, vec3 rayDir){
    return roundedCubeDist(rayOrigin, rayDir, STAR_HALF_WIDTH, STAR_CORNER_RADIUS);
}
#endif

void resolveColors(out vec3 rimColor, out vec3 coreColor, out vec3 haloColor)
{
    #ifdef COLOR_PRESET
    rimColor = Rim;
    coreColor = Core;
    haloColor = Bloom;
    #else
    float gradientU=1.0 - tempNormalized(Temperature);
    float haloBias = tempBias(Temperature);
    rimColor = sampleBlackBody(gradientU);
    coreColor = vec3(1.0,1.0, 0.9);
    haloColor = sampleBlackBody(gradientU - haloBias * 0.2);
    #endif

    rimColor = sqrt(rimColor);
    coreColor=sqrt(coreColor);
    haloColor = sqrt(haloColor);
}

vec4 computeSurfaceBrightness(float surfaceDist, vec3 rimColor, vec3 coreColor)
{
    float glow = 1.0 - surfaceDist*6.5;
    glow /= Thickness;
    glow -= 7.0;
    glow = max(glow, 0.0);
    glow *= glow;
    glow -= 0.5;

    vec4 surfaceColor = vec4(glow);
    surfaceColor.xyz -= 1.0 - rimColor * Intensity;
    surfaceColor = clamp(surfaceColor, vec4(0), vec4(1.1));
    surfaceColor.xyz *= mix(coreColor, rimColor * 1.5, clamp(0.75 - glow * Thickness,0.0, 1.0));
    surfaceColor.xyz *= sqrt(surfaceColor.xyz);

    return surfaceColor;
}

vec4 applyBloom(vec4 starColor, float surfaceDist, vec3 haloColor)
{
    float haloReach = 1.0 - surfaceDist * 6.5;
    haloReach /= Thickness;
    haloReach -= 9.5;
    haloReach *= -1.0;

    starColor = max(starColor, 0.0);
    starColor.xyz = max(starColor.xyz, haloColor*clamp(haloReach, 0.0, 1.0) / (pow(max(haloReach, 0.0)+1.0, 1.3) * 0.12) * (1.0 - surfaceDist * 2.0));
    starColor.w = pow(1.0-surfaceDist*2.2, 0.0);
    starColor *= sqrt(starColor);

    return starColor;
}

void main()
{
    vec3 rayDirection = normalize(local.fragmentPosition - local.cameraOrigin);
    vec3 rayOrigin = local.cameraOrigin;

    float surfaceDist = clamp(starDist(rayOrigin, rayDirection), 0.0, 0.5);
    #if LOD_LEVEL >= 2
    if (surfaceDist >= STAR_CUTOFF) discard;
    #endif

    vec3 rimColor, coreColor, haloColor;
    resolveColors(rimColor, coreColor, haloColor);

    vec4 starColor = computeSurfaceBrightness(surfaceDist, rimColor, coreColor);
    starColor = applyBloom(starColor, surfaceDist, haloColor);

    fragColor=starColor;
    fragBloom = starColor / 7.75;
}
