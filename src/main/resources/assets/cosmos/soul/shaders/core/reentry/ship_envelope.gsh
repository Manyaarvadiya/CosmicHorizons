#version 330 core

layout(triangles) in;
layout(triangle_strip, max_vertices = 9) out;

in VERTEX_OUT {
	vec3 position;
	vec3 normal;
	float visible;
} vertex_in[];

out GEOM_OUT {
	vec4 color;
	vec2 trailPos;
	float seed;
} geom_out;

uniform mat4 ModelMat;
uniform mat4 ViewMat;
uniform mat4 ProjMat;
uniform vec3 Direction;
uniform float Heat;
uniform float Clock;

const float LengthBase = 0.7;
const float LengthHeat = 1.9;
const float LengthPower = 3.0;
const float StripAlpha = 0.22;
const float GlowAlpha = 0.3;

float hash(vec2 point2D) {
	point2D = fract(point2D * vec2(0.1031, 0.1030));
	point2D += dot(point2D, point2D.yx + 33.33);
	return fract((point2D.x + point2D.y) * point2D.x);
}

float vnoise(vec2 point2D) {
	vec2 integerCell = floor(point2D);
	vec2 fractionalPart = fract(point2D);
	fractionalPart = fractionalPart * fractionalPart*(3.0 - 2.0 * fractionalPart);

	return mix(mix(hash(integerCell), hash(integerCell + vec2(1.0, 0.0)), fractionalPart.x), mix(hash(integerCell + vec2(0.0, 1.0)), hash(integerCell + vec2(1.0, 1.0)), fractionalPart.x), fractionalPart.y);
}

void emit(vec3 vertexPosition, float trailAcross, float trailAlong, vec3 ribbonColor, float ribbonAlpha, float ribbonSeed) {
	geom_out.color = vec4(ribbonColor, ribbonAlpha);
	geom_out.trailPos = vec2(trailAcross, trailAlong);
	geom_out.seed = ribbonSeed;
	gl_Position = ProjMat * (ViewMat * (ModelMat * vec4(vertexPosition, 1.0)));
	EmitVertex();
}

void main() {
	float clampedHeat = clamp(Heat, 0.0, 1.0);

	if (clampedHeat < 0.02) return;

	vec3 travelDirection = normalize(Direction);
	vec3 trianglePointA = vertex_in[0].position;
	vec3 trianglePointB = vertex_in[1].position;
	vec3 trianglePointC = vertex_in[2].position;

	vec3 triangleNormal = normalize(cross(trianglePointB - trianglePointA, trianglePointC - trianglePointA));
	vec3 summedVertexNormals = vertex_in[0].normal + vertex_in[1].normal + vertex_in[2].normal;

	if (dot(triangleNormal, summedVertexNormals) < 0.0) triangleNormal = -triangleNormal;

	float facing = dot(triangleNormal, travelDirection);

	if (facing < -0.05) return;

	float headOnFactor = smoothstep(0.3, 0.9, facing);
	float lengthFalloff = pow(1.0 - clamp(facing, 0.0, 1.0), LengthPower);
	float heatEase=sqrt(clampedHeat);

	// the parts taking the air head on dont get a flame, just a soft glow laid over the hull. alpha is per vertex (vertex normal vs travelDirection) so it fades out smoothly where the hull turns away
	if (headOnFactor > 0.0) {
		vec3 glowPush = travelDirection * (0.04 + 0.05*heatEase);

		for (int cornerIndex = 0; cornerIndex < 3; cornerIndex++) {
			float cornerGlow = smoothstep(0.35, 1.0, dot(normalize(vertex_in[cornerIndex].normal), travelDirection));
			emit(vertex_in[cornerIndex].position + glowPush, 0.5, 0.0, vec3(1.0, 0.62, 0.3), GlowAlpha * heatEase * cornerGlow, -1.0);
		}

		EndPrimitive();
	}

	vec3 liftOffHull = triangleNormal;
	vec3 sidewaysRaw = cross(travelDirection, liftOffHull);
	float sidewaysLength=length(sidewaysRaw);

	if (sidewaysLength < 0.001) return;

	vec3 sidewaysDirection = sidewaysRaw / sidewaysLength;

	vec3 rootColor = vec3(1.0, 0.68, 0.32);
	vec3 midColor = vec3(1.0, 0.4, 0.08);
	vec3 tipColor = vec3(0.6, 0.08, 0.02);

	int bestEdgeIndex = 0;
	float bestEdgeAlignment = -1.0;

	for (int edgeIndex = 0; edgeIndex < 3; edgeIndex++) {
		int edgeEndIndex = (edgeIndex + 1) % 3;
		vec3 edgeVector = vertex_in[edgeEndIndex].position - vertex_in[edgeIndex].position;
		float edgeAlignment = abs(dot(edgeVector, travelDirection)) / max(length(edgeVector), 0.0001);

		if (edgeAlignment > bestEdgeAlignment) {
			bestEdgeAlignment = edgeAlignment;
			bestEdgeIndex = edgeIndex;
		}
	}

	int ribbonEndIndex = (bestEdgeIndex + 1) % 3;
	vec3 ribbonStart = vertex_in[bestEdgeIndex].position;
	vec3 ribbonEnd = vertex_in[ribbonEndIndex].position;
	float ribbonSeed = dot(ribbonStart + ribbonEnd, vec3(7.13, 3.37, 5.19));
	float flickerNoise = vnoise(vec2(ribbonSeed, Clock*7.0));
	float flameLength = (LengthBase + LengthHeat * heatEase) * lengthFalloff*mix(0.45, 1.3, flickerNoise);

	// tip sways sideways so the flame actually looks alive, speed picked by trial and error
	float tipSway = sin(Clock * 9.0 + ribbonSeed) * 0.07 * flameLength;

	vec3 rootLeft = ribbonStart + liftOffHull*0.02 - sidewaysDirection * 0.08;
	vec3 rootRight = ribbonEnd + liftOffHull * 0.02 + sidewaysDirection * 0.08;
	vec3 midLeft = ribbonStart - travelDirection * flameLength*0.3 + liftOffHull * (0.03 + 0.05 * flameLength) - sidewaysDirection * 0.12;
	vec3 midRight = ribbonEnd - travelDirection * flameLength*0.3 + liftOffHull*(0.03+0.05 * flameLength) + sidewaysDirection * 0.12;
	vec3 tipLeft = ribbonStart - travelDirection * flameLength + liftOffHull * (0.05 + 0.08 * flameLength) + sidewaysDirection * (tipSway - 0.18 - 0.08 * flameLength);
	vec3 tipRight = ribbonEnd - travelDirection * flameLength + liftOffHull * (0.05 + 0.08 * flameLength) + sidewaysDirection * (tipSway + 0.18 + 0.08 * flameLength);

	float baseAlpha = StripAlpha * heatEase * mix(0.7, 1.0, flickerNoise) * (1.0 - headOnFactor);

	emit(rootLeft, 0.0, 0.0, rootColor, baseAlpha, ribbonSeed);
	emit(rootRight, 1.0, 0.0, rootColor, baseAlpha, ribbonSeed);
	emit(midLeft, 0.0, 0.3, midColor, baseAlpha * 0.85, ribbonSeed);
	emit(midRight, 1.0, 0.3, midColor, baseAlpha * 0.85, ribbonSeed);
	emit(tipLeft, 0.0, 1.0, tipColor, 0.0, ribbonSeed);
	emit(tipRight, 1.0, 1.0, tipColor, 0.0, ribbonSeed);
	EndPrimitive();
}
