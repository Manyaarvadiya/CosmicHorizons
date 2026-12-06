#version 330 core

in vec3 Position;
in vec2 UV;

out VERTEX_OUT {
	vec2 uv;
} vertex_out;

uniform mat4 ModelViewMat;
uniform mat4 ProjMat;

void main() {
    vertex_out.uv = UV;
    gl_Position = ProjMat * ModelViewMat * vec4(Position, 1.0);
}
