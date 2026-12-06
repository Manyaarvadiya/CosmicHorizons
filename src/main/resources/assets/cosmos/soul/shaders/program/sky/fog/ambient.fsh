#version 330 core
in vec2 texCoord;
uniform sampler2D AtmosphereSampler;
uniform float AmbientFade;
layout(location = 0) out vec4 fragColor;

// one tap of interleaved gradient noise, +-0.5/255, enough to break the 8 bit bands
float ditherNoise(vec2 pixel) {
    return (fract(52.9829189 * fract(dot(pixel, vec2(0.06711056, 0.00583715)))) - 0.5) / 255.0;
}
void main() {
    vec4 skySample = texture(AtmosphereSampler, texCoord);
    fragColor = vec4(skySample.rgb + ditherNoise(gl_FragCoord.xy), skySample.a) * AmbientFade;
}
