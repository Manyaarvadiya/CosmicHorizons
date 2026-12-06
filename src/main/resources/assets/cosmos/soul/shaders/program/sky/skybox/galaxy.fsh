#version 330 core
#include "cosmos:math/cube_atlas"
#include "cosmos:sky/skybox/noise"
#include "cosmos:sky/skybox/palette"
#include "cosmos:sky/skybox/stars"
#ifdef SKYBOX_TWISTED
#include "cosmos:sky/skybox/twisted"
#else
#include "cosmos:sky/skybox/field"
#endif
#ifdef SKYBOX_QUASAR
#include "cosmos:sky/skybox/quasar"
#endif
#include "cosmos:sky/skybox/params"
#include "cosmos:sky/skybox/march_config"

in vec2 texCoord;
layout(location = 0) out vec4 fragColor;

void main() {
    // colors come from the seed, overridden below if needed
    vec3 coreColor = normalizeColor(generateColorPalette(Seed, 0.));
    vec3 middleColor = normalizeColor(generateColorPalette(Seed, 1.));
    vec3 edgeColor = normalizeColor(generateColorPalette(Seed, 2.));
    #ifdef SKYBOX_QUASAR
    vec3 quasarColor = normalizeColor(generateColorPalette(Seed, 3.));
    #endif
    // starts out on the x axis, nudged up in z
    vec3 startPos = vec3(defaultDistance, 0., 0.2);

    // seed 0 falls back to the fixed default colors
    if (Seed == 0.) {
        coreColor = defaultCoreColor;
        middleColor = defaultMiddleColor;
        edgeColor = defaultEdgeColor;
        #ifdef SKYBOX_QUASAR
        quasarColor = defaultQuasarColor;
        #endif
    }
    if(Custom) {
        coreColor = CoreColor;
        middleColor = MiddleColor;
        edgeColor =EdgeColor;
        // no Distance uniform on the quasar variant, start pos stays default
        #ifdef SKYBOX_QUASAR
        quasarColor = QuasarColor;
        #else
        startPos = vec3(Distance, 0., 0.2);
        #endif
    }

    #ifdef SKYBOX_TWISTED
    // same for evry pixel so just do it once up here
    precomputeTwistRotations();
    #endif
    vec3 marchPosition = startPos;
    vec3 rayDirection = atlasToDirection(texCoord);
    vec3 accumulatedLight = vec3(0);

    // quasar beam needs the previous pos too, thats why its kept
    for (int i = 0; i < marchSteps; i++) {
        vec3 previousMarchPosition = marchPosition;
        marchPosition += rayDirection * stepSize;
        #ifdef SKYBOX_TWISTED
        accumulatedLight += evaluateGalaxyFieldWithTwist(marchPosition, coreColor, middleColor, edgeColor, startPos)*contribution;
        #else
        accumulatedLight += evaluateGalaxyField(marchPosition, coreColor, middleColor, edgeColor) * contribution;
        #endif
        #ifdef SKYBOX_QUASAR
        accumulatedLight += evaluateQuasarBeam(previousMarchPosition,marchPosition, quasarColor) * contribution;
        #endif
    }

    fragColor = vec4(accumulatedLight, 1.);

    // two star layers, differnt scale and seed shift
    fragColor.rgb += generateStarField(rayDirection, 200., 7100., 7.);
    fragColor.rgb += generateStarField(rayDirection, 300., 7200., 6.);
    fragColor.rgb *= 0.7; // manual brightness lowering - couldnt care less about a tone map
}
