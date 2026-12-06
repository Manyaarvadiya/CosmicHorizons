#version 330 core
#include "shade:soul"

layout(triangles) in;
layout(triangle_strip, max_vertices = 9) out;

in VERTEX_OUT {
	vec3 normal;
} vertex_in[];
out GEOM_OUT {
	vec4 color;
} geom_out;

uniform mat4 ModelViewMat;
uniform mat4 ProjMat;
uniform vec3 Direction;
uniform float Velocity;

const vec4 COLOR_TAIL = vec4(0.85, 0.10,0.02, 0.10);
const vec4 COLOR_MID = vec4(1.00, 0.45, 0.05, 0.20);
const vec4 COLOR_CORE = vec4(1.00, 0.95, 0.55, 0.60);

// maps a float to a stable pseudo-random 0 to 1 value
float hash(float seedValue) {
	seedValue = fract(seedValue * 0.1031);
	seedValue *= seedValue + 33.33;
	seedValue *= seedValue + seedValue;
	return fract(seedValue);
}

// folds a world position into a single seed, unique per triangle
float hashPos(vec3 worldPos) {
	worldPos = fract(worldPos * vec3(0.1031, 0.1030, 0.0973));
	worldPos += dot(worldPos, worldPos.yxz + 33.33);
	return fract((worldPos.x + worldPos.y) * worldPos.z);
}

// triangle wave as a sin replacement
float pulse(float phase) {
	float wrapped= fract(phase * 0.5);
	return 1.0 - abs(wrapped*2.0-1.0);
}
void emitVertex(vec3 modelPosition, vec4 vertexColor) {
	gl_Position = ProjMat * ModelViewMat*vec4(modelPosition, 1.0);
	geom_out.color = vertexColor;
	EmitVertex();
}
void main() {
	vec3 travelDirection = normalize(Direction);

	vec3 edge0 = gl_in[1].gl_Position.xyz-gl_in[0].gl_Position.xyz;
	vec3 edge1 = gl_in[2].gl_Position.xyz - gl_in[0].gl_Position.xyz;
	vec3 faceNormal = normalize(cross(edge0, edge1));
	float facing = dot(faceNormal, travelDirection);
	if(facing <= 0.0) return;

	vec3 barrycenter = (gl_in[0].gl_Position.xyz
		+ gl_in[1].gl_Position.xyz
		+ gl_in[2].gl_Position.xyz) / 3.0;

	// give each triangle its own random flicker speed and phase so they don't all pulse together
	float triSeed=hashPos(barrycenter);
	float slowSpeed = mix(1.8, 4.2, triSeed);
	float fastSpeed= mix(7.0, 16.0, hash(triSeed + 0.1));
	float slowPhase = triSeed;
	float fastPhase = hash(triSeed+0.3);
	float flickerMix=mix(0.15, 0.40, hash(triSeed + 0.5));

	float gameTime = SoulGame.Time * 0.5;
	float slowThrob = pulse(gameTime * slowSpeed+slowPhase);
	float fastThrob = pulse(gameTime * fastSpeed + fastPhase);
	float throb = mix(slowThrob, fastThrob, flickerMix);

	// flame length breathes with the throb and scales with speed
	float speedMul = Velocity * 2.0;
	float flameLength=mix(18.0, 30.0, throb) * speedMul;
	vec3 flameTip=barrycenter - travelDirection * flameLength*facing;

	const vec4 layerColors[3] = vec4[](COLOR_TAIL, COLOR_MID, COLOR_CORE);

	for(int layer = 0; layer < 3; layer++) {
		float layerFraction = float(layer) / 2.0;

		// outer layers spread wide, inner layers stay tight arround the barrycenter
		float spread = mix(1.0, 0.2, layerFraction);
		// tip reach pulses so the flame tip visibly breathes
		float tipReach = mix(1.0, 0.3, layerFraction) * mix(0.85, 1.15, throb);

		// faces barely catching the direction are dimmer
		vec4 flameColor = layerColors[layer] * facing * 2.0;
		flameColor.a = layerColors[layer].a * facing;

		vec3 layerBaseA=mix(barrycenter, gl_in[0].gl_Position.xyz, spread);
		vec3 layerBaseB=mix(barrycenter, gl_in[1].gl_Position.xyz, spread);
		vec3 layerBaseC = mix(barrycenter, gl_in[2].gl_Position.xyz, spread);
		vec3 layerTipPosition = mix(barrycenter, flameTip, tipReach);
		// tip vertex is fully transparent so the flame fades to nothing at the point
		emitVertex(layerBaseA, flameColor);
		emitVertex(layerBaseB, flameColor);
		emitVertex(layerTipPosition, vec4(flameColor.rgb, 0.0));
		emitVertex(layerBaseC, flameColor);
		EndPrimitive();
	}
}
