#version 330 core

#include "shade:soul"

in vec3 Position;
in vec2 UV;

uniform sampler2D Data;
uniform float AspectRatio;
const float NDC_CULL = 2.0;

const int BLOOM = 0;
const int GHOSTR = 1;
const int GHOSTB=2;

const float BLOOM_SIZE = 0.6;
const float GHOST_SIZE = 0.725;

const float GHOST_MOVE_EXP = 0.9;

const float BLOOM_EXT = 1.3;
const float STEP_MIN = 0.35;
const float STEP_MAX = 1.435;
const float GHOST_TARGET = 1.6225;
const float GHOST_MIN_R=0.23;

out FLARE_OUT {
	vec2 localUV;
	vec2 uv;
	vec2 sunScreenPos;
	vec3 sunColor;
	float bloomVisibility;
	float ghostVisibility;
} flare_out;
flat out int element;


void main() {
	int instanceIndex = gl_InstanceID;
	// 3 quads per sun: bloom, red ghost, blue ghost
	int sunIndex=instanceIndex / 3;
	int elementIndex = instanceIndex % 3;
	element = elementIndex;

	// 4 suns per pair of rows, color texel on the first row and data on the next
	int atlasCol = sunIndex & 3;
	int rowBase = (sunIndex >> 2) * 2;
	vec2 colorUV = (vec2(atlasCol, rowBase) + 0.5) / 4.0;
	vec2 dataUV = (vec2(atlasCol, rowBase + 1) + 0.5) / 4.0;

	vec3 sunTexel = texture(Data,dataUV).xyz;
	float visibility =sunTexel.z;

	float aspect=AspectRatio;

	vec2 sunNDC=(sunTexel.xy-0.5) * (2.0 * NDC_CULL);
	float edgeFade = smoothstep(1.6, 0.9, max(abs(sunNDC.x), abs(sunNDC.y)));

	float bloomFall=smoothstep(0.4, 0.85, visibility)*edgeFade * 0.678;
	float flareFall=smoothstep(0.0, 0.45, visibility) * edgeFade * 0.678;
	float bloomVis=2.5*bloomFall;
	float ghostVis=1.3 * flareFall;

	float partVis = elementIndex == BLOOM ? bloomVis : ghostVis;
	bool culled = visibility <= 0.0 || edgeFade <= 0.0 || partVis <= 0.0;

	// ndc scaled by 0.75, the / 1.5 * 2.0 on screenUV near the end undoes it
	vec2 sunPos15 = sunNDC * vec2(aspect, 1.0) * 0.75;

	vec2 quadCorner=vec2(sign(Position.x), sign(Position.z));

	vec2 quadCenter;
	vec2 cornerUV;

	if(elementIndex == BLOOM) {
		quadCenter = sunPos15;
		cornerUV = quadCenter + quadCorner * BLOOM_EXT;
	} else {
		float ghostSpread=elementIndex == GHOSTR ? 0.30 : 0.40;
		float sunDistance = length(sunPos15);
		vec2 awayFromSun = sunDistance > 1e-6 ? -sunPos15 / sunDistance : vec2(0.0);
		quadCenter = awayFromSun*pow(ghostSpread * sunDistance, GHOST_MOVE_EXP);

		float rawRadius = length(quadCenter);
		float ghostRadius = max(rawRadius, GHOST_MIN_R);
		vec2 ghostRadialDirection = rawRadius > GHOST_MIN_R ? quadCenter / ghostRadius : vec2(1.0, 0.0);
		vec2 ghostTangentDirection = vec2(-ghostRadialDirection.y, ghostRadialDirection.x);
		float stepTarget = GHOST_TARGET * (0.7 + ghostSpread);
		float radialStep = clamp(stepTarget / (2.0 * ghostRadius), STEP_MIN, STEP_MAX);
		float tangentStep = clamp(stepTarget / ghostRadius, STEP_MIN, STEP_MAX);

		cornerUV = quadCenter + ghostRadialDirection*(quadCorner.x*radialStep) + ghostTangentDirection*(quadCorner.y * tangentStep);
	}

	flare_out.uv = cornerUV;
	flare_out.localUV=quadCorner;

	float sizeScale=elementIndex == BLOOM ? BLOOM_SIZE : GHOST_SIZE;
	vec2 screenUV=quadCenter + (cornerUV - quadCenter) * sizeScale;

	vec2 quadNdc = (screenUV / 1.5) / vec2(aspect, 1.0) * 2.0;

	// outside clip space when culled
	gl_Position = culled ? vec4(2.0, 2.0,0.0, 1.0) : vec4(quadNdc, 0.0, 1.0);

	flare_out.sunScreenPos=sunPos15;
	flare_out.sunColor = texture(Data, colorUV).rgb;
	flare_out.bloomVisibility=elementIndex == BLOOM ? bloomVis : 0.0;
	flare_out.ghostVisibility = elementIndex != BLOOM ? ghostVis : 0.0;
}
