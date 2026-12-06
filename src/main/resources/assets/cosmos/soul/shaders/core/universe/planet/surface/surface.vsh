#version 330 core
#define STAGE_VERTEX
#include "cosmos:universe/planet/surface/varying"

in vec3 Position;
in vec2 UV;
in vec3 Normal;
#ifdef MATERIAL_NORMAL
in vec3 Tangent;
in vec3 Bitangent;
#endif

uniform mat4 ModelViewMat;
uniform mat4 ProjMat;
uniform mat3 ViewNormalMat;

void main() {
    vec4 viewPosition =ModelViewMat * vec4(Position, 1.0);

    io.uv = UV;
    io.fragpos = viewPosition.xyz;
    io.normal = normalize(ViewNormalMat * Normal);

    #ifdef MATERIAL_NORMAL
    io.tangent = normalize(ViewNormalMat * Tangent);
    io.bitangent = normalize(ViewNormalMat*Bitangent);
    #endif

    gl_Position = ProjMat * viewPosition;
}
