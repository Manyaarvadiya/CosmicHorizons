#version 330 core

in GEOM_OUT {
	vec4 color;
} frag_in;

layout(location = 0) out vec4 fragColor;
layout(location = 2) out vec4 fragBloom;

void main() {
	if (frag_in.color.a <= 0.01) discard;

	fragColor = frag_in.color;
	fragBloom = frag_in.color / 1.2;
}
