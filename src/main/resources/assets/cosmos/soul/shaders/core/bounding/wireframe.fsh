#version 330 core

in GEOM_OUT {
	vec3 barycentric;
	vec3 edgeMask;
} frag_in;

layout(location = 0) out vec4 fragColor;

uniform vec4 Color;
uniform float LineWidth;

void main() {
    vec3 deltas = fwidth(frag_in.barycentric);
    vec3 smoothing = deltas * LineWidth;
    vec3 thickness = smoothstep(vec3(0.0), smoothing, frag_in.barycentric);

    float showEdge0 = max(frag_in.edgeMask.y, frag_in.edgeMask.z); // edge vert1 vert2 shows if either endpoint is flagged
    float showEdge1 = max(frag_in.edgeMask.x, frag_in.edgeMask.z); // edge vert0 vert2
    float showEdge2 = max(frag_in.edgeMask.x, frag_in.edgeMask.y); // edge vert0 vert1
    vec3 edgeVisible = vec3(showEdge0, showEdge1, showEdge2);
    // hidden edges just get forced to 1.0 (never below the discard threshold)
    vec3 maskedThickness = mix(vec3(1.0), thickness, edgeVisible);

    float minDist = min(min(maskedThickness.x,maskedThickness.y), maskedThickness.z);
    float edge=1.0 - minDist;

    if (edge < 0.5) discard;

    fragColor = Color;
}
