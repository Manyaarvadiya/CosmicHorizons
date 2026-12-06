#ifndef COSMOS_GALAXY_TWISTED
#define COSMOS_GALAXY_TWISTED

#include "cosmos:sky/skybox/noise"
#include "cosmos:sky/skybox/palette"

struct TwistRot { float c1, s1, c2, s2, c3, s3; };
// 9 has to match the loop count in both functions
TwistRot twistRots[9];

// once from main before marching, not per sample
void precomputeTwistRotations() {
    for (int i = 0; i < 9; i++) {
        float iteration = float(i);
        vec2 angles = (vec2(pseudoRandom(Seed + iteration + 10.7),pseudoRandom(Seed + iteration+20.7)) - 0.5)*1.6;
        angles *= abs(angles);
        float spinAngle=pseudoRandom(Seed - iteration - 70.5) * 6.28;
        twistRots[i] = TwistRot(cos(angles.x), sin(angles.x),
        cos(angles.y), sin(angles.y),
        cos(spinAngle), sin(spinAngle));
    }
}

vec3 evaluateGalaxyFieldWithTwist(vec3 galaxyPosition, vec3 coreColor, vec3 middleColor, vec3 edgeColor, vec3 twistOrigin) {
    float density = 0.;
    vec3 twistedPosition = galaxyPosition;
    // each pas rotates the point arround origin a bit more
    for (int i = 0; i < 9; i++) {
        float iteration = float(i);
        float discFalloff = max(1. - length(twistedPosition*vec3(1.,15.,1.)), 0.);
        // pass 0 is the base disc, every other one adds on top of it
        if (i != 0) {
            // flip swaps between 1 and -1 every other pas
            float flip = fract(iteration / 2.) * 4. - 1.;
            density += 2.7 * (discFalloff * discFalloff)*5. * max(galaxyPosition.y * flip + 0.02, 0.) * max(galaxyPosition.x * flip, 0.);
        } else {
            density += 2.7 * (discFalloff * discFalloff);
        }
        TwistRot rotation = twistRots[i];
        twistedPosition = galaxyPosition - twistOrigin;
        twistedPosition.xy *= mat2(rotation.c1, rotation.s1, -rotation.s1, rotation.c1);
        twistedPosition.zy *= mat2(rotation.c2, rotation.s2, -rotation.s2, rotation.c2);
        twistedPosition.xz *= mat2(rotation.c3, rotation.s3, -rotation.s3, rotation.c3);
        twistedPosition += twistOrigin;
    }

    float voidBase = max(1. - length(galaxyPosition * vec3(1.3,17.,1.3)), 0.);
    if(density == 0. && voidBase == 0.) return vec3(0.);

    if(density != 0.) {
        density *= layeredNoiseField(twistedPosition * 7., Seed) * 95. - 34.;
    }
    if (voidBase > 0.) {
        float voidFalloff=voidBase * voidBase * voidBase;
        density= mix(density, -2.7, clamp((layeredNoiseField(galaxyPosition*7., -Seed) * 96. - 47.) * voidFalloff, 0., 1.));
    }
    return density * calculateColorGradient(galaxyPosition, coreColor, middleColor, edgeColor);
}

#endif
