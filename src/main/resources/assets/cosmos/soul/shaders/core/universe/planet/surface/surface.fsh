// got rid of sky mrt to use additive blending like jamiscus told
#version 330 core
#include "cosmos:common/targets"
#include "cosmos:lighting/wrap_diffuse"
#include "cosmos:universe/planet/surface/varying"
#include "cosmos:universe/planet/surface/material"
#ifdef MATERIAL_NORMAL
#include "cosmos:universe/planet/surface/normal_map"
#endif
#ifdef MATERIAL_GAS
#include "cosmos:universe/planet/surface/flow"
#endif

uniform sampler2D AlbedoMap;
uniform sampler2D NightMap;
uniform sampler2D EmissiveMap;
uniform sampler2D SpecularMap;
#ifdef MATERIAL_NORMAL
uniform sampler2D NormalMap;
#elif defined(MATERIAL_GAS)
uniform sampler2D FlowMap;
#endif

uniform vec3 LightDir;
uniform vec3 LightColor;

#ifdef MATERIAL_GAS
uniform float FlowSpeed;
uniform float FlowIntensity;
#endif

const float WRAP = SURFACE_WRAP;

vec4 getBaseColor() {
    vec4 staticBase = texture(AlbedoMap,io.uv);
    #ifdef MATERIAL_GAS
    return flowedAlbedo(AlbedoMap, FlowMap, io.uv, staticBase, FlowSpeed, FlowIntensity);
    #else
    return staticBase;
    #endif
}

vec3 getSurfaceNormal() {
    #ifdef MATERIAL_NORMAL
    return perturbNormal(NormalMap, io.uv, io.normal, io.tangent, io.bitangent);
    #else
    return normalize(io.normal);
    #endif
}

vec3 shadeSurface(vec3 baseColor, vec3 surfaceNormal, out float diffuseFactor, out vec3 specularLight) {
    float NdotL_raw = dot(surfaceNormal, LightDir);

    diffuseFactor = wrapDiffuse(NdotL_raw, WRAP);

    vec3 ambientLight = LightColor*Mat.AmbientStrength;
    vec3 diffuseLight=LightColor * diffuseFactor;

    specularLight = vec3(0.0);
    if (Mat.Specular && NdotL_raw > 0.0) {
        float specularRaw = texture(SpecularMap, io.uv).r;
        float specularWeight = Mat.SpecularStrength * specularRaw;
        if (specularWeight > 0.01) {
            vec3 viewDir = normalize(-io.fragpos);
            vec3 reflectDir = reflect(-LightDir, surfaceNormal);
            float specAngle=max(dot(reflectDir, viewDir), 0.0);
            if (specAngle > 0.0) {
                specularLight=LightColor * pow(specAngle, Mat.Shininess) * specularWeight;
            }
        }
    }

    vec3 litColor = (ambientLight + diffuseLight + specularLight) * baseColor;

    if ((Mat.Night || Bloom.Night) && NdotL_raw < 0.0) {
        float nightFactor = clamp(-NdotL_raw, 0.0, 1.0);
        vec4 nightColor = texture(NightMap, io.uv);
        float nightBlend = nightColor.a * nightFactor;

        if (Mat.Night)
        litColor = mix(litColor, nightColor.rgb, nightBlend);

        if (Bloom.Night)
        fragBloom += vec4(nightColor.rgb * nightFactor, nightBlend);
    }

    return litColor;
}

void main() {
    fragColor =vec4(0.0);
    fragBloom = vec4(0,0,0,1);

    vec4 baseColor= getBaseColor();
    float baseAlpha = baseColor.a;
    if(baseAlpha < 0.01) discard;

    vec3 surfaceNormal = getSurfaceNormal();

    float diffuseFactor;
    vec3 specularLight;
    vec3 finalRGB = shadeSurface(baseColor.rgb, surfaceNormal, diffuseFactor,specularLight);

    fragColor = vec4(finalRGB, baseAlpha);

    if (Bloom.Day) {
        vec3 dayLitColor = (LightColor*diffuseFactor + specularLight) * baseColor.rgb;
        fragBloom += vec4(dayLitColor*Bloom.Strength * 0.375, diffuseFactor);
    }

    if (Mat.Emissive) {
        vec4 emissive = texture(EmissiveMap, io.uv);
        fragColor += emissive;
        fragBloom += emissive;
    }
}
