#version 330 core
#include "cosmos:common/targets"
#include "cosmos:universe/skybox/comet"

in vec3 localPos;

const int MAX_STARS = 22;

const float BloomStrength = 0.35;
uniform int StarCount;
uniform vec3 StarStartDir[MAX_STARS];
uniform vec3 StarTangentDir[MAX_STARS];
uniform float StarTravelLen[MAX_STARS];
uniform float StarU[MAX_STARS];
uniform float Alpha;

void main()
{
	if (StarCount == 0 || Alpha < 0.01) discard;

	vec3 skyDirection = normalize(localPos);
	float brightness= 0.0;

	for (int i = 0; i < StarCount; i++) {
		brightness += cometBrightness(skyDirection, StarStartDir[i], StarTangentDir[i], StarTravelLen[i], StarU[i]);
		if (brightness >= 1.0) break;
	}

	brightness = clamp(brightness, 0.0, 1.0);
	if(brightness <= 0.001) discard;

	vec3 starColor = vec3(1.0, 0.98, 0.92) * brightness;
	// same fade as the skybox, otherwise the shooting stars pop in at full strength while the rest is still dim
	fragColor = vec4(starColor, brightness * Alpha);

	fragBloom = vec4(starColor * BloomStrength * Alpha, brightness * Alpha);
}