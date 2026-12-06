#version 330 core
in vec2 texCoord;
out vec4 fragColor;

uniform sampler2D Depth;
uniform mat4 ProjMat;
uniform mat4 ViewMat;

uniform int StarCount;
uniform vec3 StarWorldPos[8];
uniform float StarRadius[8];

const float NDC_CULL = 2.0;
const float CLEAR_EPS = 1e-5;

// 4 stars per row, every star takes two cells, type 1 is this position one (star_color does type 0)
void main(){
    ivec2 cellCoordinate = ivec2(texCoord*4.0);
    int column = cellCoordinate.x;
    int rowHalf = cellCoordinate.y >> 1;
    int cellType = cellCoordinate.y & 1;
    int sunIndex = rowHalf*4 + column;

    if (sunIndex >= StarCount || cellType != 1) discard;

    vec3 starWorldPosition = StarWorldPos[sunIndex];
    float starHalfRadius = StarRadius[sunIndex] / 2.0;
    vec4 starClip = ProjMat * ViewMat * vec4(starWorldPosition, 1.0);

    // behind the camera, 0 visible
    if (starClip.w <= 0.0) {
        fragColor = vec4(0.5, 0.5, 0.0, 1.0);
        return;
    }

    vec2 starNdc = starClip.xy / starClip.w;
    // ndc squeezed into 0..1 so stars a bit off screen still get a position
    vec2 sunUV = starNdc/(2.0 * NDC_CULL) + 0.5;

    if (max(abs(starNdc.x), abs(starNdc.y)) > NDC_CULL) {
        fragColor = vec4(sunUV, 0.0, 1.0);
        return;
    }

    vec2 depthUV = starNdc * 0.5 + 0.5;
    float viewDistance = starClip.w;

    float ndcRadiusX = (ProjMat[0][0] * starHalfRadius) / max(viewDistance, 0.001);
    float ndcRadiusY = (ProjMat[1][1] * starHalfRadius) / max(viewDistance, 0.001);
    vec2 uvRadius = max(vec2(ndcRadiusX, ndcRadiusY) * 0.5, vec2(0.0015));

    float visibleSum = 0.0;
    float weightSum = 0.0;
    // centre counts double, then rings around it. visible = share of taps that hit the far plane
    visibleSum += step(1.0 - CLEAR_EPS, texture(Depth, depthUV).r) * 2.0;
    weightSum += 2.0;

    const int RINGS = 3;
    const int PER_RING = 8;
    const float RING_STEP_ANGLE = 6.28318530718 / float(PER_RING);
    for (int ring = 1; ring <= RINGS; ring++) {
        float ringFraction = float(ring) / float(RINGS);
        vec2 ringRadiusUV = uvRadius * ringFraction;
        float ringTurn = float(ring) * 0.39269908;
        for (int i = 0; i < PER_RING; i++) {
            float angle = RING_STEP_ANGLE * float(i) + ringTurn;
            vec2 sampleOffset = vec2(cos(angle), sin(angle)) * ringRadiusUV;
            float sampledDepth = texture(Depth, depthUV + sampleOffset).r;
            visibleSum += step(1.0 - CLEAR_EPS, sampledDepth);
            weightSum += 1.0;
        }
    }

    float visibleFraction = visibleSum / weightSum;
    fragColor = vec4(sunUV, visibleFraction, 1.0);
}