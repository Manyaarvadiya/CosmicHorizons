#version 330 core

in vec2 texCoord;

uniform sampler2D DepthSampler;
uniform sampler2D AtmosphereSampler;
uniform vec3 UnprojectX;
uniform vec3 UnprojectY;
uniform vec3 UnprojectZ;
uniform vec3 UnprojectW;
uniform vec3 UnprojectDenom;
uniform float UnprojectDenomW;
uniform vec3 FogParams;
// x = projection m22, y = projection m32, z = longest view ray per unit of forward depth (0 turns the early out off)
uniform vec3 DepthCull;

layout(location = 0) out vec4 fragColor;

void main() {
    float depth = texelFetch(DepthSampler, ivec2(gl_FragCoord.xy), 0).r;

    if (depth >= 1.0) discard;

    // cheap early out: a pixel can never be further than forwardDistance * rayScale, so if even that is inside the fog start there is nothing to do
    if (DepthCull.z > 0.0) {
        float forwardDistance = abs(DepthCull.y / (depth * 2.0 - 1.0 + DepthCull.x));
        if (forwardDistance * DepthCull.z <= FogParams.y) discard;
    }

    vec2 ndc = texCoord*2.0 - 1.0;
    float ndcZ = depth * 2.0 - 1.0;
    vec3 unprojectedPoint = UnprojectX * ndc.x + UnprojectY * ndc.y + UnprojectZ*ndcZ + UnprojectW;
    float denom=dot(UnprojectDenom, vec3(ndc,ndcZ)) + UnprojectDenomW;
    vec3 cameraToFragment = unprojectedPoint / denom;

    // cylinder shaped distance, height does not add on top of the horizontal one
    float cylinderDistanceSquared = max(dot(cameraToFragment.xz, cameraToFragment.xz), cameraToFragment.y * cameraToFragment.y);


    // FogParams.x is a squared distance, closer than that gets no fog and we skip the sqrt
    if(cylinderDistanceSquared <= FogParams.x) {
        discard;
    }

    float fogAmount = clamp((sqrt(cylinderDistanceSquared) - FogParams.y) * FogParams.z, 0.0, 1.0);
    fragColor = vec4(texture(AtmosphereSampler, texCoord).rgb, fogAmount * fogAmount * (3.0 - 2.0 * fogAmount));
}
