#version 330 core
#include "shade:soul"
#include "shade:normal_utils"


uniform sampler2D Albedo;

in VS_OUT {
	vec2 uv;
	vec3 normal;
} fs_in;

layout(location = 0) out vec4 fragColor;
layout(location = 1) out vec4 fragNormal;
layout(location = 2) out vec4 fragBloom;
layout(location = 3) out vec4 fragAlbedo;
void main() {
	fragBloom = vec4(0,0,0,1);
	vec4 baseColor = texture(Albedo, fs_in.uv);
	if (baseColor.a <= 0.01) discard;

	float shade;
	if (fs_in.normal.y > 0.5) {
		shade = 1.00; // +Y
	} else if (fs_in.normal.y < -0.5) {
		shade = 0.65; // -Y
	} else if (fs_in.normal.x > 0.5) {
		shade = 0.85; // +X
	} else if (fs_in.normal.x < -0.5) {
		shade = 0.80; // -X
	} else if (fs_in.normal.z > 0.5) {
		shade = 0.85; // +Z
	} else {
		shade = 0.80; // -Z
	}

	baseColor.rgb *= shade;

	fragColor = baseColor;
	fragAlbedo = texture(Albedo, fs_in.uv);
	fragNormal=vec4(packNormal(fs_in.normal), 0.0, 1.0);
}