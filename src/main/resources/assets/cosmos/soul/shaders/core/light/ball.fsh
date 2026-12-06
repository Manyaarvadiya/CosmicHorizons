#version 330 core
#include "shade:soul"
#include "shade:normal_utils"

uniform sampler2D Albedo;
uniform vec4 Color;

in VS_OUT {
	vec2 uv;
	vec3 normal;
} fs_in;

layout(location = 0) out vec4 fragColor;
layout(location = 2) out vec4 fragBloom;
layout(location = 1) out vec4 fragNormal;
layout(location = 3) out vec4 fragAlbedo;

void main() {
	fragBloom = vec4(0,0,0,1);
	vec4 baseColor = texture(Albedo, fs_in.uv);

	fragAlbedo = baseColor;
	fragColor = baseColor + Color * mix(1.0, 0.01, Color.r * 0.5 + Color.g * 0.5);
	fragNormal = vec4(packNormal(fs_in.normal), 0.0, 1.0);
}
