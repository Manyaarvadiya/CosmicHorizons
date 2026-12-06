#version 400 core

in vec3 Position;
in vec2 UV;
in vec3 Normal;

uniform mat4 ModelMat;
uniform mat4 ViewMat;
uniform mat4 ProjMat;
uniform mat3 NormalMat;

out VS_OUT {
	vec2 uv;
	vec3 worldPos;
	vec3 worldNormal;
} vs_out;

void main() {
	vec4 worldPosition = ModelMat * vec4(Position, 1.0);

	vs_out.uv = UV;
	vs_out.worldPos = worldPosition.xyz;
	vs_out.worldNormal = NormalMat * Normal;

	gl_Position = ProjMat * ViewMat * worldPosition;
}
