#version 330 core

in vec3 Position;

out vec3 localPos;

uniform mat4 ModelViewMat;
uniform mat4 ProjMat;

void main()
{
	localPos =Position;

	gl_Position = ProjMat * ModelViewMat * vec4(Position, 1.0);
}