// got rid of sky mrt to use additive blending like jamiscus told
#version 330 core
#include "cosmos:common/targets"

in vec2 uv;

uniform sampler2D Skybox;
uniform float Alpha;
uniform float SunGazeTime;

void main()
{
	fragBloom = vec4(0.0, 0.0,0.0, 1.0);
	if (Alpha < 0.01) discard;

	vec4 skySample = texture(Skybox, uv);
	float eyeAdjust = smoothstep(0.0, 1.0, SunGazeTime);
	// dims by 0.57789 at most
	float dimAmt = 1.0 - eyeAdjust * 0.57789;

	fragColor = vec4(skySample.rgb * dimAmt, skySample.a * Alpha);
}
