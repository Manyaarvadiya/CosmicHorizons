#ifndef COSMOS_SKYBOX_COMET
#define COSMOS_SKYBOX_COMET

const float StarWidth = 0.003;
const float GrowFrac = 0.12;
const float FadeStart = 0.5;

const float StarWidthD2 = 1.0 - cos(StarWidth);
const float StarWidthD2Wide = 1.0 - cos(StarWidth * 0.35);
const float HeadGlowD2 = 1.0 - cos(StarWidth*2.2);

vec3 onGreatCircle(vec3 startDir, vec3 tangentDir, float arcAngle)
{
	return normalize(startDir * cos(arcAngle) + tangentDir * sin(arcAngle));
}

float cometBrightness(vec3 skyDirection,vec3 startDir, vec3 tangentDir, float travelLen, float travelProgress)
{
	vec3 planeNormal = normalize(cross(startDir, tangentDir));
	float distFromPlane = abs(dot(skyDirection, planeNormal));
	if (distFromPlane > (travelLen + StarWidth * 3.0)) return 0.0;

	float headDist = travelLen * travelProgress;

	float tailFactor;
	if (travelProgress < GrowFrac){
		tailFactor = smoothstep(0.0, GrowFrac, travelProgress);
	} else if (travelProgress < FadeStart) {
		tailFactor = 1.0;
	} else {
		tailFactor =1.0 - smoothstep(FadeStart, 1.0, travelProgress);
	}

	float maxTailLen = travelLen * 0.5;
	float tailLen = maxTailLen*tailFactor;
	float tailDist = max(headDist - tailLen, 0.0);
	float arcLen = max(headDist - tailDist, 0.0001);

	vec3 projDir = skyDirection - planeNormal * dot(skyDirection, planeNormal);
	float projLen = length(projDir);
	if (projLen < 0.0001) return 0.0;
	projDir /= projLen;

	float angleOnCircle=atan(dot(projDir, tangentDir), dot(projDir, startDir));
	float closestAngle = clamp(angleOnCircle, tailDist, headDist);
	vec3 closestPoint = onGreatCircle(startDir, tangentDir, closestAngle);
	float angDistD2 = 1.0 - clamp(dot(skyDirection, closestPoint), -1.0, 1.0);

	float tailPosition = clamp((closestAngle - tailDist) / arcLen, 0.0, 1.0);
	float widthD2 =mix(StarWidthD2Wide, StarWidthD2, tailPosition);
	float core = smoothstep(widthD2, 0.0,angDistD2);
	float falloff = pow(tailPosition, 1.6);

	vec3 headPoint = onGreatCircle(startDir, tangentDir, headDist);
	float headGlowD2 = 1.0 - clamp(dot(skyDirection, headPoint), -1.0, 1.0);
	float headGlow = smoothstep(HeadGlowD2, 0.0, headGlowD2);

	return clamp((core * falloff + headGlow) * tailFactor, 0.0, 1.0);
}

#endif