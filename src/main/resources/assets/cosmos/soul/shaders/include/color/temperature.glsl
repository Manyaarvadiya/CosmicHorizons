#ifndef COSMOS_COLOR_TEMPERATURE
#define COSMOS_COLOR_TEMPERATURE

uniform sampler2D Gradient;


const float TEMP_MIN = 700.0;
const float TEMP_MAX = 30000.0;
const float TEMP_MID = (TEMP_MIN + TEMP_MAX) / 2.0;

vec3 sampleBlackBody(float coolness) {
    // lookup x is 1 - coolness, middle row of the gradient
    return texture(Gradient, vec2(clamp(1.0 - coolness, 0.0, 1.0), 0.5)).rgb;
}

float tempNormalized(float temperatureKelvin) {
    return clamp((temperatureKelvin - TEMP_MIN) / (TEMP_MAX - TEMP_MIN), 0.0, 1.0);
}

float tempBias(float temperatureKelvin) {
    return (temperatureKelvin - TEMP_MID) / (TEMP_MAX - TEMP_MID);
}

#endif
