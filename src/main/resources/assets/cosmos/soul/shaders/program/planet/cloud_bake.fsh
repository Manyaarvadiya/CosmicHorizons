#version 330 core
#include "cosmos:universe/planet/cloud/atlas"
#include "cosmos:universe/planet/cloud/bake_field"

layout(location = 0) out vec4 fragColor;

uniform float Size;
uniform float Wind;
// face width of the atlas in texels, the fbo is 3 x 2 faces of this
uniform float FacePx;
// 0, 1 or 2: which keyframe of the ring this call bakes (the CPU side masks the write down to that colour channel)
uniform float KeyframeIndex;

void main() {
    // CloudBakery scissors the draw to the rows it wants this call, so every fragment that runs is one that is
    // needed. the texel comes from gl_FragCoord (not from the quad uv) so it does not matter what the post quad does
    CloudOctaves octaves = cloudOctaves(Size, FacePx / 512.0);
    float windStretch = 1.0 / (1.0 + Wind * 3.0);
    float keyframeClock = KeyframeIndex * KEYFRAME_Z_CELLS / MORPH_Z_RATE;
    float shape = bakedCloudShape(cloudTexelToDirection(gl_FragCoord.xy, FacePx), keyframeClock, windStretch, octaves);
    // all channels get the same value, the colour mask does the rest
    fragColor = vec4(shape, shape, shape, 1.0);
}
