#version 330 core
in vec2 texCoord;
out vec4 fragColor;

uniform sampler2D Depth;
uniform sampler2D DhDepth;
uniform mat4 ProjMat;
uniform mat4 ViewMat;

uniform int StarCount;
uniform vec3 StarWorldPos[8];
uniform float StarRadius[8];
uniform int DhEnabled;
uniform int DhReverseZ;

const float NDC_CULL = 2.0;
const float CLEAR_EPS = 1e-5;

float openSkyAt(vec2 screenUv) {
    float vanillaSeesSky = step(1.0 - CLEAR_EPS, texture(Depth, screenUv).r);
    if (DhEnabled == 0) return vanillaSeesSky;
    float dhTerrainDepth = texture(DhDepth, screenUv).r;
    float dhSeesSky = DhReverseZ != 0 ? (dhTerrainDepth <= 0.0 ? 1.0 : 0.0) : (dhTerrainDepth >= 1.0 ? 1.0 : 0.0);
    return vanillaSeesSky * dhSeesSky;
}

// 4 stars per row, every star takes two cells, type 1 is this position one (star_color does type 0)
void main(){
    ivec2 starCell = ivec2(texCoord*4.0);
    int starColumn = starCell.x;
    int starRow = starCell.y >> 1;
    int starOrPositionCell = starCell.y & 1;
    int starNumber = starRow*4 + starColumn;

    if (starNumber >= StarCount || starOrPositionCell != 1) discard;

    vec3 starPosInWorld = StarWorldPos[starNumber];
    float starRadiusHalf = StarRadius[starNumber] / 2.0;
    vec4 starOnClip = ProjMat * ViewMat * vec4(starPosInWorld, 1.0);

    // behind the camera, 0 visible
    if (starOnClip.w <= 0.0) {
        fragColor = vec4(0.5, 0.5, 0.0, 1.0);
        return;
    }

    vec2 starOnScreen = starOnClip.xy / starOnClip.w;
    // ndc squeezed into 0..1 so stars a bit off screen still get a position
    vec2 packedStarSpot = starOnScreen/(2.0 * NDC_CULL) + 0.5;

    if (max(abs(starOnScreen.x), abs(starOnScreen.y)) > NDC_CULL) {
        fragColor = vec4(packedStarSpot, 0.0, 1.0);
        return;
    }

    vec2 depthLookupUv = starOnScreen * 0.5 + 0.5;
    float howDeepStarIs = starOnClip.w;

    float discWidth = (ProjMat[0][0] * starRadiusHalf) / max(howDeepStarIs, 0.001);
    float discHeight = (ProjMat[1][1] * starRadiusHalf) / max(howDeepStarIs, 0.001);
    vec2 starDiscUv = max(vec2(discWidth, discHeight) * 0.5, vec2(0.0015));

    float openSkyHits = 0.0;
    float totalTaps = 0.0;
    // centre counts double, then rings around it. visible = share of taps that hit the far plane
    openSkyHits += openSkyAt(depthLookupUv) * 2.0;
    totalTaps += 2.0;

    const int RINGS = 3;
    const int PER_RING = 8;
    const float RING_STEP_ANGLE = 6.28318530718 / float(PER_RING);
    for (int ring = 1; ring <= RINGS; ring++) {
        float howFarOutRing = float(ring) / float(RINGS);
        vec2 ringSize = starDiscUv * howFarOutRing;
        float ringTwist = float(ring) * 0.39269908;
        for (int tap = 0; tap < PER_RING; tap++) {
            float tapAngle = RING_STEP_ANGLE * float(tap) + ringTwist;
            vec2 tapOffset = vec2(cos(tapAngle), sin(tapAngle)) * ringSize;
            openSkyHits += openSkyAt(depthLookupUv + tapOffset);
            totalTaps += 1.0;
        }
    }

    float starUncoveredAmount = openSkyHits / totalTaps;
    fragColor = vec4(packedStarSpot, starUncoveredAmount, 1.0);
}
