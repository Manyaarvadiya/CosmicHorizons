#version 330 core
#include "cosmos:color/temperature"

in vec2 texCoord;
out vec4 fragColor;

uniform int StarCount;
uniform vec4 StarColor_Temp[8];
uniform bool Enabled;

void main() {

    if (!Enabled) {
        discard;
    }

    ivec2 cellCoordinate = ivec2(texCoord * 4.0);
    int column = cellCoordinate.x;
    int rowHalf = cellCoordinate.y >> 1;
    int cellType = cellCoordinate.y & 1;
    int sunIndex = rowHalf*4 + column;

    if (sunIndex >= StarCount || cellType != 0) discard;

    vec4 sunColor = StarColor_Temp[sunIndex];
    vec3 resolvedColor;

    // alpha over 0.5 = temperature, look it up in the black body gradient. else rgb as is
    if (sunColor.a > 0.5) {
        float gradientU = 1.0 -tempNormalized(sunColor.a);
        float bias = tempBias(sunColor.a);
        resolvedColor = sampleBlackBody(gradientU - bias * 0.2);
        resolvedColor = sqrt(resolvedColor);
        resolvedColor *= 0.5 + 0.7 * tempNormalized(sunColor.a);
    } else {
        resolvedColor = sunColor.rgb;
    }

    fragColor = vec4(resolvedColor,1.0);
}