#version 330 core

in vec2 texCoord;
uniform sampler2D Composite;
out vec4 fragColor;

void main() {
    vec4 flareTexel = texture(Composite, texCoord);
    // empty texels add nothing, discard saves the blend read on the full res target
    if (flareTexel.a <= 0.0) discard;
    fragColor = flareTexel;
}