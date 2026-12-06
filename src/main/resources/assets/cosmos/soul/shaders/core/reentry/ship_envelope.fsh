#version 330 core

in GEOM_OUT {
	vec4 color;
	vec2 trailPos;
	float seed;
} frag_in;

layout(location = 0) out vec4 fragColor;
layout(location = 2) out vec4 fragBloom;

uniform float Clock;

const float Brightness = 1.3;
const float BloomScale = 0.18;
const float BloomCap = 0.15;

float hash(vec2 point2D) {
	point2D = fract(point2D * vec2(0.1031, 0.1030));
	point2D += dot(point2D, point2D.yx + 33.33);
	return fract((point2D.x + point2D.y) * point2D.x);
}

float vnoise(vec2 point2D) {
	vec2 integerCell = floor(point2D);
	vec2 fractionalPart = fract(point2D);
	fractionalPart = fractionalPart * fractionalPart * (3.0 - 2.0 * fractionalPart);

	return mix(mix(hash(integerCell), hash(integerCell+vec2(1.0, 0.0)), fractionalPart.x), mix(hash(integerCell + vec2(0.0, 1.0)), hash(integerCell + vec2(1.0, 1.0)), fractionalPart.x), fractionalPart.y);
}

void main() {
	vec4 colorSample = frag_in.color;

	// seed below zero is the soft glow on the nose, no streak shaping on that one
	if (frag_in.seed < -0.5){
		float glowStrength=colorSample.a * (0.92 + 0.08 * sin(Clock * 6.0));
		vec3 glow = colorSample.rgb * glowStrength * Brightness;

		if(glowStrength <= 0.002) discard;

		fragColor = vec4(glow, 1.0);
		fragBloom = vec4(min(glow * BloomScale * 2.0, vec3(BloomCap)), 1.0);
		return;
	}

	float acrossStrip = 1.0 - pow(abs(frag_in.trailPos.x * 2.0 - 1.0), 3.0);
	float flowNoise = vnoise(vec2(frag_in.seed + frag_in.trailPos.y * 4.0 - Clock * 24.0, frag_in.trailPos.x * 2.0));
	float stripAlpha = colorSample.a*acrossStrip * mix(0.35, 1.5, flowNoise);

	if (stripAlpha <= 0.002) discard;

	vec3 stripColor = colorSample.rgb * stripAlpha * Brightness;

	fragColor = vec4(stripColor, 1.0);
	fragBloom = vec4(min(stripColor * BloomScale, vec3(BloomCap)), 1.0);
}
