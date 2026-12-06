#version 330 core
#define STAGE_VERTEX
#include "cosmos:universe/planet/ring/flat/varying"

in vec3 Position;

uniform mat4 ModelMat;
uniform mat3 NormalMat;
uniform mat4 ViewMat;
uniform mat4 ProjMat;

uniform float InScale;
uniform float OutScale;

const float ROOT3 = 1.73205080757;

void main(){
    // 2.828427 is 2 * sqrt(2)
    float edgeMix = length(Position.xz) * 2.828427 - 1.0;
    float ringScale = mix(InScale*ROOT3,OutScale, edgeMix);


    vec4 modelPos = ModelMat * vec4(Position * ringScale, 1.0);

    io.uv = Position.xz * (ringScale / OutScale);
    io.normal = normalize(NormalMat * vec3(0.0, 1.0, 0.0));
    io.fragpos = modelPos.xyz;

    vec4 viewPos = ViewMat * modelPos;
    io.depth = max(-viewPos.z, 1e-3);

    gl_Position = ProjMat * viewPos;
}
