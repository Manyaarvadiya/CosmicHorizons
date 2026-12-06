#version 330 core

layout(location = 0) out vec4 fragColor;
uniform sampler2D Diffuse;
uniform vec2 ScreenSize;

void main() {
    vec2 uv = gl_FragCoord.xy / ScreenSize;
    fragColor = texture(Diffuse, uv);
}
