#version 330 core
in vec3 Position;
in vec2 UV;

uniform mat4 ModelViewMat;
uniform mat4 ProjMat;


out vec2 uv;

void main()
{
	uv = UV;
	gl_Position = ProjMat * ModelViewMat * vec4(Position,1.0);
}