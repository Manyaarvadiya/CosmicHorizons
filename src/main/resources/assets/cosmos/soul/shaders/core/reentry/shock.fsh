#version 400 core
#include "shade:soul"

in VS_OUT {
	vec2 uv;
	vec3 worldPos;
	vec3 worldNormal;
} fs_in;

layout(location = 0) out vec4 fragColor;
layout(location = 2) out vec4 fragBloom;

uniform sampler2D Albedo;
uniform vec3 Direction;
uniform float Velocity;

const float PixelSize = 0.05;

const vec4 COLOR_NONE =vec4(0.0, 0.0, 0.0, 0.0);
const vec4 COLOR_OUTER = vec4(1.0, 0.2, 0.0, 1.0);
const vec4 COLOR_MIDDLE = vec4(1.0, 1.0, 0.0, 1.0);
const vec4 COLOR_INNER = vec4(1.2, 1.2, 1.2,1.0);
// floor on the input, so it only changes at whole numbers
float hash(float cellInput) {
	return fract(floor(cellInput) * fract(floor(cellInput) * 3.6237) * 0.843);
}

float noise(vec3 point) {
	vec3 cellFrac = fract(point);
	vec3 cell = floor(point);
	// lerp weights are 1 - frac, no smoothing
	vec3 oneMinusFrac = 1.0 - cellFrac;
	float cellHash = dot(cell, vec3(1.2, 3.7, 6.1));

	return mix(
		mix(mix(hash(cellHash + 1.2 + 3.7+6.1), hash(cellHash + 3.7 + 6.1), oneMinusFrac.x),
			mix(hash(cellHash + 1.2 + 6.1), hash(cellHash + 6.1), oneMinusFrac.x), oneMinusFrac.y),
		mix(mix(hash(cellHash + 1.2+3.7), hash(cellHash + 3.7), oneMinusFrac.x),
			mix(hash(cellHash + 1.2), hash(cellHash), oneMinusFrac.x), oneMinusFrac.y), oneMinusFrac.z
	) * 2.0 - 1.0;
}
// samples two octaves of noise and combines them into one distortion value
float flameNoise(vec2 flameUV, float flameTime) {
	float coarse = noise(vec3(flameUV * 10.0, fract(flameTime) * 150.0));
	float fine = noise(vec3(flameUV * 30.0, fract(flameTime * 1.3) * 150.0));
	return coarse + fine / 3.0;
}

// projects world position onto two axes perpendicular to travel direction
// gives a stable 2d coordinate for sampling noise regardless of camera angle
vec2 worldToFlameUV(vec3 pixelPos, vec3 travelDirection) {
	vec3 axisA=normalize(cross(travelDirection, vec3(1.0, 0.0, 0.3)));
	vec3 axisB=normalize(cross(travelDirection, axisA));
	return vec2(dot(pixelPos, axisA), dot(pixelPos, axisB));
}

// maps flame intensity through the color ramp, outer edge to white hot core
vec4 flameRamp(float intensity) {
	if (intensity <= 0.01) return COLOR_NONE;
	if (intensity < 1.0) return mix(COLOR_NONE, COLOR_OUTER, intensity);
	if(intensity < 2.5) return mix(COLOR_OUTER, COLOR_MIDDLE, (intensity - 1.0) / 1.5);
	if (intensity < 4.0) return mix(COLOR_MIDDLE,COLOR_INNER, (intensity - 2.5) / 1.5);
	return COLOR_INNER;
}

void main() {
	vec3 upwindDirection = normalize(-Direction);
	vec3 normal = normalize(fs_in.worldNormal);

	float facing = -dot(normal,upwindDirection);

	vec3 snappedPos = floor(fs_in.worldPos / PixelSize) * PixelSize;
	vec2 flameUV=worldToFlameUV(snappedPos, upwindDirection);
	float flameTime = SoulGame.Time / 200.0;
	float distortionAmount = flameNoise(flameUV, flameTime);

	float flameIntensity = (facing + distortionAmount * 0.4) * Velocity*4.0;
	vec4 flameColor=flameRamp(flameIntensity);

	vec4 albedo=texture(Albedo, fs_in.uv);
	albedo.rgb *= 0.5;

	fragColor = albedo + flameColor;

	float bloomMask = smoothstep(-1.35, 0.4, facing);
	fragBloom = vec4(0.0, 0.0, 0.0, 1.0 - bloomMask);
}
