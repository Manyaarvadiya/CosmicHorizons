#version 330 core
#define STAGE_VERTEX
#include "cosmos:lighting/wrap_diffuse"
#include "cosmos:universe/planet/surface/lod/varying"

in vec3 Position;
in vec2 UV;
in vec3 Normal;
#ifdef NEEDS_PER_FRAGMENT_LIGHT
in vec3 Tangent;
in vec3 Bitangent;
#endif

uniform mat4 ModelViewMat;
uniform mat4 ProjMat;
uniform mat3 ViewNormalMat;

void main() {
    io.uv = UV;

    // light is done per fragment now, per vertex lighting moved the terminator on the low lods
    io.normal = normalize(ViewNormalMat * Normal);

    #ifdef NEEDS_PER_FRAGMENT_LIGHT
    io.tangent = normalize(ViewNormalMat * Tangent);
    io.bitangent = normalize(ViewNormalMat * Bitangent);
    #endif

    gl_Position = ProjMat * ModelViewMat * vec4(Position, 1.0);
}
