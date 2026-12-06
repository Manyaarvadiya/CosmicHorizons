#version 330 core
in vec2 texCoord;

layout(location = 0) out vec4 fragColor;
layout(location = 1) out vec4 fragNormal;
layout(location = 2) out vec4 fragBloom;
layout(location = 3) out vec4 fragAlbedo;

uniform vec2 SS_ScreenDimensions;
uniform float Gradient; // -1 = no vignette, 0 = normal, 1 = full black
uniform float Size;
uniform float Softness;

void main() {
    // only fragColor gets drawn, the other targets are zeroed
    fragNormal =vec4(0.0);
    fragBloom = vec4(0.0);
    fragAlbedo = vec4(0.0);


    vec2 pixelPos=texCoord*SS_ScreenDimensions;
    // distance in pixels to the closest screen edge
    float edgeDist = min(min(pixelPos.x, SS_ScreenDimensions.x - pixelPos.x),
                         min(pixelPos.y, SS_ScreenDimensions.y - pixelPos.y));

    float fullness = clamp(Gradient, 0.0, 1.0);
    // size grows to half of the longest screen side as it goes to full
    float size = mix(Size, max(SS_ScreenDimensions.x, SS_ScreenDimensions.y) * 0.5, fullness);
    float softness=mix(Softness, 1.0, fullness);

    float vignette = 1.0 - smoothstep(0.0,size,edgeDist);
    // vignette goes toward 1.0 across the whole screen as Gradient approches 1
    vignette = mix(vignette, 1.0, fullness);

    // below 0 it fades out, -1 is gone
    float alpha = Gradient >= 0.0 ? 1.0 : clamp(Gradient + 1.0, 0.0, 1.0);

    fragColor = vec4(0.0, 0.0, 0.0, vignette * softness*alpha);
}