#version 330 core
#include "shade:soul"
#include "shade:normal_utils"
in VS_OUT {
	vec2 uv;
	vec3 normal;
	vec3 normalView;
	vec3 tangent;
	vec3 bitangent;
	vec3 localPos;
	vec3 toLight;
} fs_in;

layout(location = 0) out vec4 fragColor;
layout(location = 1) out vec4 fragNormal;
layout(location= 2) out vec4 fragBloom;
layout(location= 3) out vec4 fragAlbedo;

uniform sampler2D Albedo;
uniform sampler2D Normal;
uniform sampler2D Emissive;
uniform vec3 LightColor;
// 0 in space, 1 in a planet dimension
uniform float PlanetLook;

const float AmbientStrength = 0.03;
const float WrapAmount = 0.3514823;
// down on a planet the dark side should still be readable and the bloom a lot calmer, more minecrafty
const float PlanetAmbient = 0.2;
const float PlanetWrap = 0.55;
const float PlanetBloom = 0.2;
const float BloomThreshold = 0.4;
const float BloomBrightScale = 0.4;

void main(){
	fragColor = vec4(0);
	fragBloom = vec4(0.0, 0.0, 0.0, 1.0);
	fragNormal = vec4(0.0, 0.0, 0.0, 1.0);

	vec4 baseColor = texture(Albedo, fs_in.uv);
	float baseAlpha = baseColor.a;
	fragAlbedo = baseColor;
	if (baseAlpha < 0.01) discard;

	vec3 rawNormal = texture(Normal, fs_in.uv).rgb;
	mat3 tangentToWorld = mat3(fs_in.tangent, fs_in.bitangent, fs_in.normal);
	vec3 surfaceNormal = normalize(tangentToWorld * (rawNormal * 2.0 - 1.0));

	vec3 lightDirection = normalize(fs_in.toLight - fs_in.localPos);
	float lightAlign = dot(surfaceNormal, lightDirection);
	float wrapAmount = mix(WrapAmount, PlanetWrap, PlanetLook);
	float diffuseFactor = max((lightAlign + wrapAmount) / (1.0 + wrapAmount), 0.0);

	vec3 ambientLight = LightColor * mix(AmbientStrength, PlanetAmbient, PlanetLook);
	vec3 diffuseLight = LightColor*diffuseFactor;

	vec3 finalColor = (ambientLight+diffuseLight * 1.5) * baseColor.rgb;
	fragColor = vec4(finalColor, baseAlpha);

	vec4 emissive = texture(Emissive, fs_in.uv);
	fragColor += emissive;

	float brightness = max(finalColor.r, max(finalColor.g, finalColor.b));
	vec3 brightBloom = finalColor * max(brightness-BloomThreshold, 0.0) * BloomBrightScale;
	float bloomScale = mix(1.0, PlanetBloom, PlanetLook);
	fragBloom = vec4((emissive.rgb / 5.9 + brightBloom + diffuseLight / 15) * bloomScale, 1.0);
	fragNormal = vec4(packNormal(fs_in.normalView), 0.0, 1.);
}
