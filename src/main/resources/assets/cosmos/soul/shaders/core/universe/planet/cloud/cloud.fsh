// got rid of sky mrt to use additive blending like jamiscus told
#version 330 core
#include "cosmos:lighting/wrap_diffuse"
#ifdef CLOUD_BAKED
#include "cosmos:universe/planet/cloud/baked_density"
#else
#include "cosmos:universe/planet/cloud/density"
#endif


layout(location = 0) out vec4 fragColor;

uniform vec3 LightDir;
uniform vec3 LightColor;
uniform vec4 CloudColor;
uniform float AmbientStrength;

const float WRAP = SURFACE_WRAP;
vec4 shadeCloud(float density) {
    vec3 surfaceNormal = normalize(io.normal);
    float NdotL = dot(surfaceNormal, LightDir);
    float wrapped = wrapDiffuse(NdotL, WRAP);

    vec3 ambient = vec3(AmbientStrength);
    // thin edges sit a bit darker than the dense middle, 8 steps like the density so it stays pixel art
    float bodyShade = 0.78 + 0.22 * density;
    vec3 litColor = (ambient + 0.8 * wrapped * LightColor) * CloudColor.rgb * bodyShade;
    float alpha = clamp(
        density * max(wrapped, 0.8),
        0.0,
        CloudColor.a
    );

    return vec4(litColor, alpha);
}

void main() {
    float density = getCloudDensity();
    if (density < 0.05) discard;

    fragColor = shadeCloud(density);
}