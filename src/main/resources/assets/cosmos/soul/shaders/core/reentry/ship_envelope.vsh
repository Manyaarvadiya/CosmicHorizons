#version 330 core

in vec3 Position;
in vec3 Normal;
in ivec4 BoneID;
in vec4 BoneWeight;

uniform mat4 BoneTransforms[250];
uniform vec3 Direction;

out VERTEX_OUT {
	vec3 position;
	vec3 normal;
	float visible;
} vertex_out;

const vec3 BoxCenter[3] = vec3[3](vec3(0.0, 0.90625, 0.0), vec3(-1.03125, 0.5, 0.0), vec3(1.03125, 0.5, 0.0));
const vec3 BoxHalf[3] = vec3[3](vec3(0.625, 0.71875, 0.75), vec3(0.40625, 0.5, 1.5), vec3(0.40625, 0.5, 1.5));

mat4 skinMatrix() {
	float weightSum = BoneWeight.x + BoneWeight.y + BoneWeight.z + BoneWeight.w;

	if (weightSum < 0.0001) {
		return mat4(1.0);
	}

	return (BoneWeight.x * BoneTransforms[BoneID.x]
		+ BoneWeight.y*BoneTransforms[BoneID.y]
		+ BoneWeight.z * BoneTransforms[BoneID.z]
		+ BoneWeight.w * BoneTransforms[BoneID.w]) / weightSum;
}

float airVisible(vec3 vertexPosition, vec3 travelDirection) {
	vec3 inverseDirection = 1.0 / (travelDirection + vec3(0.000001));

	for (int i = 0; i < 3; i++) {
		vec3 boxLow = BoxCenter[i]-BoxHalf[i] + vec3(0.02);
		vec3 boxHigh = BoxCenter[i] + BoxHalf[i] - vec3(0.02);
		vec3 tToLowFace = (boxLow - vertexPosition) * inverseDirection;
		vec3 tToHighFace = (boxHigh - vertexPosition)*inverseDirection;
		vec3 tNearAxes = min(tToLowFace, tToHighFace);
		vec3 tFarAxes = max(tToLowFace, tToHighFace);
		float boxEnter = max(max(tNearAxes.x, tNearAxes.y), tNearAxes.z);
		float boxLeave = min(min(tFarAxes.x, tFarAxes.y), tFarAxes.z);

		if (boxLeave > max(boxEnter, 0.0)) return 0.0;
	}

	return 1.0;
}

void main() {
	mat4 skinTransform = skinMatrix();
	vec3 skinnedPosition = (skinTransform * vec4(Position, 1.0)).xyz;

	vertex_out.position = skinnedPosition;
	vertex_out.normal = normalize(mat3(skinTransform) * Normal);
	vertex_out.visible = airVisible(skinnedPosition, normalize(Direction));

	gl_Position = vec4(skinnedPosition, 1.0);
}
