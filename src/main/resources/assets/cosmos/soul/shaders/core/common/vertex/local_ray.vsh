#version 330 core
#define STAGE_VERTEX
#include "cosmos:common/local_ray"

in vec3 Position;

uniform mat4 ModelViewMat;
uniform mat4 InvModelViewMat;
uniform mat4 ProjMat;

#ifdef LOCAL_RAY_SUN
uniform vec3 LightDir;
#endif

void main(){
    setupLocalRay(Position, InvModelViewMat);
#ifdef LOCAL_RAY_SUN
    local.sunDirection = normalize(mat3(InvModelViewMat) * LightDir);
#endif
    gl_Position = ProjMat * ModelViewMat * vec4(Position, 1.0);
}