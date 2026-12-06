#version 330 core

layout(triangles) in;
layout(triangle_strip, max_vertices = 3) out;

in VERTEX_OUT {
	vec2 uv;
} vertex_in[];

out GEOM_OUT {
	vec3 barycentric;
	vec3 edgeMask;
} geom_out;

void main() {
    vec3 edges = vec3(vertex_in[0].uv.x, vertex_in[1].uv.x, vertex_in[2].uv.x);

    gl_Position = gl_in[0].gl_Position;
    geom_out.barycentric = vec3(1.0, 0.0, 0.0);
    geom_out.edgeMask = edges;
    EmitVertex();

    gl_Position = gl_in[1].gl_Position;
    geom_out.barycentric = vec3(0.0, 1.0, 0.0);
    geom_out.edgeMask = edges;
    EmitVertex();

    gl_Position =gl_in[2].gl_Position;
    geom_out.barycentric = vec3(0.0, 0.0, 1.0);
    geom_out.edgeMask = edges;
    EmitVertex();

    EndPrimitive();
}
