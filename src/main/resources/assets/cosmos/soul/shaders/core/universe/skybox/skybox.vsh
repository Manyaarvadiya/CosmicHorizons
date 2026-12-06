#version 330 core

in vec3 Position;
in vec2 UV;

out vec2 uv;

uniform mat4 ModelViewMat;
uniform mat4 ProjMat;

void main()
{
	uv = UV;

	gl_Position = ProjMat * ModelViewMat*vec4(Position, 1.0);
}
