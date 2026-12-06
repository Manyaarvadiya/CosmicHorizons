#version 330 core

in vec3 Position;

uniform mat4 ModelViewMat;
uniform mat4 ProjMat;
uniform vec3 Field;
uniform vec2 Size;
uniform vec2 FadeRange;
uniform float Altitude;
uniform vec3 CurtainShape;
uniform vec3 CurtainPlace;
uniform vec3 CurtainAxis;
uniform vec3 CurtainWave;
uniform vec3 CurtainPhaseA;
uniform vec3 CurtainPhaseB;
uniform vec3 CurtainPhaseC;
uniform vec3 CurtainPulse;
uniform float CellPhase;

out VERTEX_OUT {
	vec3 boxPos;
	flat vec3 camLocal;
	flat vec4 info;
	flat vec3 extra;
} vertex_out;

const float OVERLAP = 1.7;
const float CELL_WIDTH = 6.0;
float cellHash(float cellId, float saltValue) {
	return fract(sin(cellId * 12.9898 + saltValue) * 43758.5453);
}

float cellBlink(float cellValue, float saltValue) {
	float blinkRate = 1.0 + floor(cellHash(cellValue, saltValue) * 3.0);
	float phaseShift = cellHash(cellValue + 17.0, saltValue) * 6.2831853;
	float oscVal = sin(CellPhase * blinkRate + phaseShift);
	return 1.0 - 0.8*smoothstep(0.6, 0.97, oscVal);
}

void main() {
	float reach = Field.x;
	float pillars = Field.y;
	float waveScale=Field.z;

	float curtainCenter = CurtainShape.x;
	float spanLength=CurtainShape.y;
	float bendAmount = CurtainShape.z;

	float pillarPos = ((float(gl_InstanceID) + CurtainPulse.y + 0.5) / pillars) * 2.0 - 1.0;
	float spacing = 2.0 * spanLength / pillars;
	float alongPos=curtainCenter + pillarPos * spanLength;
	float reachFrac = pillarPos * spanLength / reach;

	float swayAngle1 = alongPos * CurtainWave.x * 0.8 + CurtainPhaseA.x;
	float swayAngle2 = alongPos * CurtainWave.x * 1.7 + CurtainPhaseA.y;
	float swayAngle3 = alongPos * CurtainWave.x*3.3 + CurtainPhaseA.z;
	float riseAngle1 = alongPos * CurtainWave.x*1.3 + CurtainPhaseB.x;
	float riseAngle2 = alongPos * CurtainWave.x*2.9 + CurtainPhaseB.y;

	float swayAmount = (bendAmount * reachFrac * reachFrac + CurtainAxis.z * (sin(swayAngle1) * 0.14 + sin(swayAngle2) * 0.045+sin(swayAngle3) * 0.012)) * reach;
	float slope = 2.0 * bendAmount * reachFrac + CurtainWave.y * (cos(swayAngle1) * 0.112 + cos(swayAngle2)*0.0765 + cos(swayAngle3) * 0.0396);
	float riseAmount = (sin(riseAngle1) * 0.20 + sin(riseAngle2) * 0.08) * Size.x;
	vec2 direction2D = CurtainAxis.xy;
	vec2 perpendicular=vec2(-direction2D.y, direction2D.x);
	vec2 curtainXZ = direction2D*alongPos + perpendicular * (CurtainPlace.x + swayAmount);
	vec3 centerPos = vec3(curtainXZ.x, CurtainPlace.z + riseAmount, curtainXZ.y);

	vec3 cameraOffset = vec3(0.0, -Altitude, 0.0) - centerPos;
	float edgeEnv=1.0 - smoothstep(0.45, 1.0, abs(pillarPos));
	float waveMul=0.75 + 0.25 * sin(alongPos * waveScale * 1.9 + CurtainPhaseB.z);
	// one blink cell per CELL_WIDTH pillars, neighbours get mixed so it doesnt pop
	float cellPos = (float(gl_InstanceID) + CurtainPulse.y + 0.5) / CELL_WIDTH;
	float cellBase = floor(cellPos);
	float cellMix = smoothstep(0.0, 1.0, fract(cellPos));
	float blinkMul = mix(cellBlink(cellBase, CurtainWave.z), cellBlink(cellBase + 1.0, CurtainWave.z), cellMix);
	float brightness = waveMul * edgeEnv * CurtainPulse.x*blinkMul;

	if(brightness < 0.004 || length(cameraOffset) > FadeRange.y+CurtainPlace.y + spacing * 2.0) {
		// outside clip space, instance gets dropped
		gl_Position=vec4(2.0,2.0, 2.0, 1.0);
		return;
	}

	// 1 / sqrt(1 + slope^2)
	float slopeNorm = inversesqrt(1.0 + slope*slope);
	vec2 tangent=normalize(direction2D + perpendicular*slope);
	vec3 axisX =vec3(tangent.x,0.0, tangent.y);
	vec3 axisZ= vec3(-tangent.y, 0.0, tangent.x);

	float halfLen=0.5*OVERLAP * spacing / slopeNorm;
	float tipHeightFraction = clamp(0.78 + 0.22 * sin(alongPos * waveScale*2.6 + CurtainPhaseC.x) + 0.1*sin(alongPos * waveScale * 5.3 + CurtainPhaseC.y), 0.55, 1.0);
	float curtainHeight = CurtainPlace.y*(0.5 + 0.5 * edgeEnv);


	vec3 boxLocal = Position * vec3(2.0 * halfLen, curtainHeight, Size.y);
	vec3 worldPos = centerPos + axisX*boxLocal.x + axisZ * boxLocal.z + vec3(0.0, boxLocal.y,0.0);

	vertex_out.boxPos=boxLocal;
	vertex_out.camLocal = vec3(dot(cameraOffset, axisX), cameraOffset.y, dot(cameraOffset, axisZ));
	vertex_out.info = vec4(tipHeightFraction, brightness, halfLen, curtainHeight);
	vertex_out.extra = vec3(CurtainPulse.z + 0.08 * sin(alongPos * waveScale * 1.4+CurtainPhaseC.z), alongPos + CurtainWave.z, slopeNorm);

	gl_Position = ProjMat * ModelViewMat*vec4(worldPos, 1.0);
}
