#version 330 core

uniform sampler2D Albedo;
in vec2 uv;

layout(location = 0) out vec4 fragColor;

void main()
{
    fragColor = texture(Albedo, uv);
    //fragColor = vec4(1.0);
}