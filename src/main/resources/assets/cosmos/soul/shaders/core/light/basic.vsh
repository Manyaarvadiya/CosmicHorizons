#version 330 core
#include "shade:soul"

in vec3 Position;
in vec2 UV;
in vec3 Normal;

uniform mat4 ModelMat;
uniform mat3 NormalMat;


out VS_OUT {
	vec2 uv;
	vec3 normal;
} vs_out;

void main() {
	vs_out.uv = UV;
	vs_out.normal = mat3(SoulCamera.ViewMat) * (NormalMat * Normal);

	vec4 world = ModelMat * vec4(Position, 1.0);
	gl_Position =SoulCamera.ProjMat * SoulCamera.ViewMat_NoTranslation * world;
}
