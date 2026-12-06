#version 400 core
#include "shade:soul"

in vec3 Position;
in vec2 UV;
in vec3 Normal;

uniform mat4 ModelMat;
uniform mat4 ViewMat;
uniform mat4 ProjMat;
uniform mat3 NormalMat;
uniform sampler2D Noise;
uniform bool Layer;
uniform bool Squared;
uniform float Reach;
uniform float Thin;
uniform float Seed;
uniform float Spin;
uniform float Sink;
uniform vec3 Lean;
uniform float ModelBottom;
uniform float ModelTop;

out VERTEX_OUT {
    vec2 uv;
    vec3 normal;
    vec3 view;
    float height;
} vertex_out;

const float INFLATE = 0.5;
const float WILD = 0.4;
const float BOTTOM_PUSH = 0.3;
const float THICKNESS = 1.25;
const float TOP_GROW = 3.0;
const float GROW_POWER = 2.0;
const float MIN_REACH = 0.55;
const float MIN_BODY = 0.8;
const float MIN_STRETCH = 0.05;
const float LEAN_BEND=1.6;

// puts p on the square outline that has half size length(p)
vec2 circleToSquare(vec2 point2D) {
    float radius = length(point2D);
    float maxAxis = max(abs(point2D.x), abs(point2D.y));
    return (maxAxis > 0.0001) ? point2D * (radius / maxAxis) : point2D;
}

// snaps the normal to whichever of x / z is bigger
vec3 squareNormal(vec3 normal) {
    float xzMag = length(normal.xz);
    if (abs(normal.x) >= abs(normal.z))
       return normalize(vec3(sign(normal.x) * xzMag, normal.y,0.0));
    else
       return normalize(vec3(0.0, normal.y, sign(normal.z) * xzMag));
}

vec2 rotate(vec2 point2D, float angle) {
    float sinA= sin(angle);
    float cosA = cos(angle);
    return vec2(point2D.x * cosA - point2D.y * sinA, point2D.x * sinA + point2D.y * cosA);
}

float noiseMag(vec2 noiseUV, float heightFraction) {
    float stormTime = float(SoulGame.Time);
    float noiseU = noiseUV.x + Seed*0.137;
    float noiseA = texture(Noise, vec2(noiseU, noiseUV.y + stormTime / 50.0)).r;
    float noiseB = texture(Noise, vec2(noiseU, noiseUV.y+stormTime / 25.0)).r;
    float rawNoise = Layer ? (noiseA * 9.2 + noiseB * 8.2) : (noiseA*8.5 + noiseB * 7.2);
    float meanNoise = Layer ? 8.7 : 7.85;
    return (meanNoise * INFLATE + (rawNoise - meanNoise) * WILD) * mix(BOTTOM_PUSH, 1.0, heightFraction);
}
vec2 clampToShell(vec2 pushedPos, float floorRadius) {
    float pushedMag = max(abs(pushedPos.x), abs(pushedPos.y));
    if (pushedMag > 0.0001 && pushedMag < floorRadius)
       pushedPos *= floorRadius / pushedMag;
    return pushedPos;
}

void main(){
    vec3 stormCenter = ModelMat[3].xyz;
    vec3 worldPos = (ModelMat * vec4(Position, 1.0)).xyz;

    float spanLength = ModelTop - ModelBottom;
    float heightT = clamp((Position.y - ModelBottom) / spanLength, 0.0, 1.0);
    float height = max(length(ModelMat[1].xyz) * spanLength, 0.0001);
    float holdBack=mix(1.0 - Reach, 1.0, heightT);
    float yStretch=max(Reach,MIN_STRETCH);
    float widthBase = THICKNESS * mix(MIN_REACH,1.0, Reach) * mix(MIN_BODY, 1.0, Thin);
    float grow = widthBase * (1.0 + TOP_GROW*pow(heightT, GROW_POWER));
    float growSlope=widthBase * TOP_GROW * GROW_POWER * pow(heightT, GROW_POWER - 1.0) / height;

    vec2 offsetFromCenter = worldPos.xz - stormCenter.xz;
    vec3 normal = normalize(NormalMat*Normal);
    normal = normalize(vec3(normal.x / grow,(normal.y-growSlope * dot(offsetFromCenter, normal.xz) / grow) / yStretch, normal.z / grow));

    vec2 shapedOffset = offsetFromCenter * grow;
    vec3 outNormal = normal;
    if (Squared) {
       shapedOffset = circleToSquare(shapedOffset);
       outNormal = squareNormal(normal);
    }

    float noiseAmt = noiseMag(UV, heightT);
    vec2 pushedXZ = shapedOffset + outNormal.xz * noiseAmt;
    if (Squared)
       pushedXZ = clampToShell(pushedXZ, length(offsetFromCenter * grow));

    vec2 turnedXZ = rotate(pushedXZ, Spin);
    vec2 turnedNormal = rotate(outNormal.xz, Spin);
    float riseAmount = (holdBack - heightT) * height - Sink+outNormal.y*noiseAmt;
    float bendAmount = pow(holdBack, LEAN_BEND) * height;
    vec3 displaced = vec3(stormCenter.x+turnedXZ.x + Lean.x * bendAmount, worldPos.y + riseAmount, stormCenter.z+turnedXZ.y + Lean.z * bendAmount);

    vertex_out.uv = UV;
    vertex_out.normal = vec3(turnedNormal.x, outNormal.y, turnedNormal.y);
    vertex_out.view = displaced;
    vertex_out.height = heightT;

    gl_Position = ProjMat * ViewMat * vec4(displaced,1.0);
}
