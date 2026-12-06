#version 330
#include "shade:soul"
#include "shade:normal_utils"
in vec2 texCoord;
uniform sampler2D NormalSampler;
uniform sampler2D DepthSampler;
uniform sampler2D AlbedoSampler;
uniform sampler2D ShadowSampler;

uniform vec3 LightDir;
uniform vec3 LightColor;
uniform float Pixelation;
uniform bool Blur;
uniform mat4 LightProjectionViewMat;
uniform vec3 CameraPositionFract;

layout(location = 0) out vec4 fragColor;
layout(location = 2) out vec4 fragBloom;

// whole vec4 goes through *2-1, w ends up as 1*2-1 = 1
vec4 uvToNDC(vec2 uv, float depth) {
    return vec4(uv, depth, 1.0)*2.0-1.0;
}

vec4 uvToView(vec2 uv, float depth) {
    vec4 ndc = uvToNDC(uv, depth);
    vec4 viewPos = SoulCamera.InvProjMat * ndc;
    return viewPos/viewPos.w;
}

float hardShadow(sampler2D shadowMap,vec3 shadowUV, float bias) {
    if (any(lessThan(shadowUV.xy,vec2(0.0))) || any(greaterThan(shadowUV.xy, vec2(1.0))))
    return 0.0;

    float occluderDepth = texture(shadowMap,shadowUV.xy).r;
    return shadowUV.z > occluderDepth + bias ? 1.0 : 0.0;
}

// snaps the position to a 1/gridScale grid in world space, camera fract is added first so the grid stays still when moving
// the gridScale/1000 is a small nudge before the floor
vec3 pixelate(vec3 cameraRelativePosition, float gridScale) {
    return floor((cameraRelativePosition+CameraPositionFract)*gridScale - (gridScale/1000)) / gridScale - CameraPositionFract+0.5 / gridScale;
}

void main() {
    float depth = texture(DepthSampler, texCoord).r;
    if (depth >= 1.0) { discard; }

    vec4 albedo = texture(AlbedoSampler, texCoord);
    vec3 toLight = normalize(-LightDir);

    vec4 camRelPos = vec4(mat3(SoulCamera.InvViewMat) * uvToView(texCoord, depth).xyz, 1.0);

    // 1 or less means pixelation is off
    if (Pixelation > 1) camRelPos.xyz = pixelate(camRelPos.xyz, Pixelation);

    vec3 normalRaw = textureNormal(NormalSampler, texCoord);
    vec3 normalWorld = normalize(mat3(SoulCamera.InvViewMat) * normalRaw);
    float lightDot = max(dot(normalWorld, toLight), 0.0);
    float ambientAmt=0.25;
    vec4 shadowClip = LightProjectionViewMat * camRelPos;
    vec3 shadowCoord = shadowClip.xyz / shadowClip.w;
    vec3 shadowUV = (shadowCoord+1.0) * 0.5;

    float shadow = 0.0;
    // past the light far plane stays lit
    if (shadowCoord.z <= 1.0) {
        float shadowBias=0.00075;
        float minBias = 0.00001;
        // bias shrinks the more the surface faces the light
        shadowBias = mix(shadowBias, minBias, lightDot);
        if (lightDot > 0.0) {
            if (Blur) {
                // 3x3 arround the snapped shadow texel, averaged
                vec2 texelSize = 1.0 / vec2(textureSize(ShadowSampler, 0));
                vec2 snapUV = floor(shadowUV.xy / texelSize)*texelSize;

                float shadowSum = 0.0;
                for (int tapX = -1; tapX <= 1; tapX++) {
                    for (int tapY=-1; tapY <= 1; tapY++) {
                        vec2 tapOffset = vec2(tapX, tapY) * texelSize;
                        shadowSum += hardShadow(ShadowSampler, vec3(snapUV + tapOffset, shadowUV.z), shadowBias);
                    }
                }
                shadow = shadowSum/9.0;
            } else {
                shadow = hardShadow(ShadowSampler, shadowUV, shadowBias);
            }
        }
    }

    // alpha of fragColor carries how lit it is
    float litAmmount = (1.0 - shadow) * lightDot;
    float lightTerm = ambientAmt + litAmmount;

    vec3 litColor = albedo.rgb * LightColor * lightTerm;
    // lightTerm is the mix amount too
    vec3 blendedBaseColor = mix(albedo.rgb, litColor, lightTerm);

    fragColor = vec4(blendedBaseColor, litAmmount);

    fragBloom = vec4(litColor, litAmmount * 0.14321);
}