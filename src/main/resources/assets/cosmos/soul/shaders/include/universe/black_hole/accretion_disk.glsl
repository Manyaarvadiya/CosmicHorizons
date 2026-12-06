#ifndef COSMOS_BLACK_HOLE_ACCRETION_DISK
#define COSMOS_BLACK_HOLE_ACCRETION_DISK

#include "cosmos:common/constants"
#include "cosmos:common/time"
#include "cosmos:math/sdf"
#include "cosmos:math/intersect"
#include "cosmos:universe/black_hole/horizon"
#ifdef COLOR_TEMPERATURE
#include "cosmos:color/temperature"
#endif

struct Accretion {
    vec3 Inner;
    vec3 Middle;
    vec3 Outer;
    vec3 Bloom;
    vec3 Params;
    float BloomStrength;
};

uniform Accretion Disc;

#ifdef COLOR_TEMPERATURE
uniform float Temperature;
#endif

const float DISK_INNER_EDGE = 0.12;

void resolveDiskColors(out vec3 inner, out vec3 middle, out vec3 outer,out vec3 bloomColor) {
    #ifdef COLOR_TEMPERATURE
    float temperatureNorm = tempNormalized(Temperature);
    float gradientU = 1.0 - temperatureNorm;
    float outBias = tempBias(Temperature) * 2.0;
    middle = sampleBlackBody(gradientU);
    inner = middle * 5.0;
    middle *= middle * 1.2;

    outer = sampleBlackBody(gradientU - outBias);
    outer *= outer * outer * outer * outer * outer*outer;

    float brightnessBias = mix(0.45, 0.8,temperatureNorm*5.0);
    inner = sqrt(inner);
    middle = sqrt(middle);
    outer = sqrt(outer) * brightnessBias;
    bloomColor =outer;
    #else
    inner = sqrt(Disc.Inner);
    middle = sqrt(Disc.Middle);
    outer = sqrt(Disc.Outer);
    bloomColor = Disc.Bloom;
    #endif
}

float hash(float cellInput){ return fract(cellInput * cellInput * 3.2); }
float valueNoise(vec2 position2D) {
    vec2 cellCoordinate = floor(position2D);
    vec2 smoothWeight = position2D - cellCoordinate;
    smoothWeight *= smoothWeight * (3. - 2. * smoothWeight);

    float hashBase=cellCoordinate.x + cellCoordinate.y * 37.4;

    return mix(
        mix(hash(hashBase), hash(hashBase + 1.), smoothWeight.x),
        mix(hash(hashBase + 37.4), hash(hashBase + 38.4), smoothWeight.x),
        smoothWeight.y
    )*2. - 1.;
}

vec3 computeDiskColor(vec2 diskPos, vec3 inner, vec3 middle, vec3 outer) {
    // snaps to a grid and halves the scale in the same step (x*50 / 100)
    diskPos = round(diskPos*50.) / 100.;
    // length becomes the super16 distance so the bands come out squarish
    diskPos = normalize(diskPos) * super16ellipsoidSDF(vec3(diskPos, 0));

    float accSize = Disc.Params.x;
    float accSpeed = Disc.Params.y;
    float accTwist = Disc.Params.z;

    float radialPos = (length(diskPos) - DISK_INNER_EDGE) / (1. - DISK_INNER_EDGE) / accSize;
    float spin = mod(SS_GameTime / 20. * accSpeed * 0.8 - length(diskPos) * accTwist, PI);
    float cosSpin = cos(spin);
    // spinAngle is in [0, PI) so sin is never negative
    float sinSpin = sqrt(1. - cosSpin * cosSpin);

    radialPos += valueNoise(diskPos*mat2(cosSpin, sinSpin, -sinSpin, cosSpin) * 15.) * 0.35 + 0.2;
    radialPos = max(radialPos, 0.);

    if (radialPos > 1.) return vec3(0.);

    vec3 bandCol = mix(inner, outer,round(radialPos));
    return mix(bandCol, middle, 1. - abs(radialPos * 2. - 1.));
}
bool applyDiskPass(Ray ray, float slabSize, float lensStrength, vec3 horizonCrossing,
                   vec3 cameraPos, vec3 inner, vec3 middle, vec3 outer,
out vec4 diskResult, vec4 bloomGlow) {

    float diskT=rayBoxIntersect(ray, diskSlab(slabSize)).x;
    vec3 diskHit = rayAt(ray, diskT);

    if (diskT >= 0. && diskT <= length(cameraPos)
    // with strong lensing only count the hit if the horizon crossing and camera are on opposite sides of y = 0
    && (lensStrength < 5. || horizonCrossing.y * cameraPos.y <= 0.)
    && super16ellipsoidSDF(diskHit) > HORIZON_SURFACE) {
        vec3 diskColor = computeDiskColor(diskHit.xz, inner, middle, outer);

        if (length(diskColor) > 0.) {
            diskResult=vec4(diskColor, 1) + bloomGlow*0.3;
            return true;
        }
    }
    return false;
}

#endif