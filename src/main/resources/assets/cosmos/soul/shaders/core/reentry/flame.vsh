#version 330 core

in vec3 Position;
in vec3 Normal;

out VERTEX_OUT {
	vec3 normal;
} vertex_out;

void main() {
	vertex_out.normal = Normal;
	gl_Position = vec4(Position, 1.0);
}
