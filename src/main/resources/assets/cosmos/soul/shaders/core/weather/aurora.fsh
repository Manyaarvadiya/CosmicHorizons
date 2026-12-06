// got rid of sky mrt to use additive blending like jamiscus told
#version 330 core

in VERTEX_OUT {
	vec3 boxPos;
	flat vec3 camLocal;
	flat vec4 info;
	flat vec3 extra;
} frag_in;

layout(location = 0) out vec4 fragColor;
layout(location = 2) out vec4 fragBloom;

uniform vec3 TopColor;
uniform vec3 UpperColor;
uniform vec3 MidColor;
uniform vec3 BottomColor;
uniform vec2 Size;
uniform vec2 FadeRange;
uniform vec2 RayPhase;
uniform float Gradient;
uniform float Blend;

const float DENSITY=0.03;

vec2 rayBox(vec3 rayOrigin,vec3 rayDirection, vec3 boxHalfExtent) {
	vec3 inverseDirection = 1.0 / rayDirection;
	vec3 tToLowFace=(-boxHalfExtent - rayOrigin) * inverseDirection;
	vec3 tToHighFace = (boxHalfExtent - rayOrigin) * inverseDirection;
	vec3 tNearAxes = min(tToLowFace, tToHighFace);
	vec3 tFarAxes = max(tToLowFace, tToHighFace);
	float tEnter = max(max(tNearAxes.x, tNearAxes.y), tNearAxes.z);
	float tExit = min(min(tFarAxes.x, tFarAxes.y), tFarAxes.z);
	return vec2(max(tEnter,0.0), tExit);
}

void main() {
	vec3 localCameraOrigin = frag_in.camLocal;
	vec3 rayDirection = normalize(frag_in.boxPos - localCameraOrigin);
	float tipHeightFraction = frag_in.info.x;
	float halfLen = frag_in.info.z;
	float curtainHeight = frag_in.info.w;
	float halfDepth=Size.y * 0.5;

	vec2 boxSpan = rayBox(localCameraOrigin, rayDirection, vec3(halfLen, curtainHeight * 0.5, halfDepth));
	if (boxSpan.y <= boxSpan.x) discard;

	float midT = (boxSpan.x + boxSpan.y) * 0.5;
	float farFade = 1.0 - smoothstep(FadeRange.x, FadeRange.y, midT);
	float fadeAmount = farFade * farFade * smoothstep(Size.x * 0.15, Size.x * 0.45, midT);

	if (fadeAmount <= 0.0) {
		discard;
	}

	vec3 curtainHitPosition=localCameraOrigin + rayDirection*midT;
	float fromTop = clamp(0.5-curtainHitPosition.y / curtainHeight, 0.0, 1.0);
	vec2 crossSectionPosition = vec2(curtainHitPosition.x / halfLen, curtainHitPosition.z / halfDepth);
	float softEdge = clamp(1.0 - dot(crossSectionPosition, crossSectionPosition), 0.0, 1.0);
	// squared 3 times, so ^8
	vec2 edgePower8 = crossSectionPosition*crossSectionPosition;
	edgePower8 *= edgePower8;
	edgePower8 *= edgePower8;
	float edge = max(clamp(1.0 - edgePower8.x-edgePower8.y, 0.0, 1.0), softEdge * 0.18);
	float along = frag_in.extra.y+curtainHitPosition.x * frag_in.extra.z;
	float streakWave = clamp(0.5 + 0.28 * sin(along*0.105 + RayPhase.x) + 0.2 * sin(along * 0.19 - RayPhase.y) + 0.12 * sin(along * 0.43 + RayPhase.x * 2.0), 0.0, 1.0);
	float rayTip = clamp(tipHeightFraction + 0.22 * (streakWave - 0.5), 0.35, 1.0);

	float below = max(rayTip - fromTop, 0.0);
	// extra glow where fromTop reaches rayTip, drops off fast
	float hemBoost = 1.0+1.5 * exp(-below*14.0);
	float tipFade = 1.0 - clamp((fromTop - rayTip) * 12.0, 0.0, 1.0);
	float wobble = 0.88 + 0.12*sin(fromTop*10.0 + RayPhase.x * 3.0);
	float heightFade = mix(fromTop*fromTop * fromTop, 1.0,Gradient);
	float streakMul = 0.35 + 0.65 * streakWave * streakWave;

	float density = heightFade * tipFade * edge * hemBoost * wobble * streakMul * (boxSpan.y - boxSpan.x) * DENSITY;
	float alpha=density / (1.0 + density);

	if (alpha < 0.002){
		discard;
	}

	float colorPos = clamp(fromTop + frag_in.extra.x, 0.0, 1.0);
	vec3 ribbonColor;


	if (colorPos < 0.4) {
		ribbonColor = mix(TopColor, UpperColor, colorPos / 0.4);
	} else if (colorPos < 0.7) {
		ribbonColor = mix(UpperColor, MidColor, (colorPos - 0.4) / 0.3);
	} else {
		ribbonColor = mix(MidColor, BottomColor, (colorPos - 0.7) / 0.3);
	}

	vec4 auroraColor = vec4(ribbonColor * 1.2, 1.0) * alpha * fadeAmount * Blend * frag_in.info.y;
	fragColor = auroraColor / 1.3;
	fragBloom = fragColor * 0.5;
}
