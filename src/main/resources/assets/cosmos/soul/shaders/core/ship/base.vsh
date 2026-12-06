#version 330 core

in vec3 Position;
in vec2 UV;
in vec3 Normal;
in vec3 Tangent;
in vec3 Bitangent;
in ivec4 BoneID;
in vec4 BoneWeight;

uniform mat4 ModelMat;
uniform mat3 NormalMat;
uniform mat4 ViewMat;
uniform mat4 ProjMat;
uniform vec3 LightPosition;
uniform mat4 BoneTransforms[250];

out VS_OUT {
	vec2 uv;
	vec3 normal;
	vec3 normalView;
	vec3 tangent;
	vec3 bitangent;
	vec3 localPos;
	vec3 toLight;
} vs_out;

mat4 skinMatrix() {
	float weightSum = BoneWeight.x + BoneWeight.y + BoneWeight.z + BoneWeight.w;

	if (weightSum < 0.0001) {
		return mat4(1.0);
	}

	return (BoneWeight.x * BoneTransforms[BoneID.x]
	+ BoneWeight.y * BoneTransforms[BoneID.y]
	+ BoneWeight.z * BoneTransforms[BoneID.z]
	+ BoneWeight.w * BoneTransforms[BoneID.w]) / weightSum;
}

void main() {
	mat4 skinTransform = skinMatrix();
	mat3 skinRotation = mat3(skinTransform);
	vec4 skinnedPosition = skinTransform*vec4(Position, 1.0);
	mat4 modelView = ViewMat * ModelMat;
	vec3 localPos= mat3(ModelMat) * skinnedPosition.xyz;

	vs_out.uv = UV;
	vs_out.normal = normalize(NormalMat * (skinRotation * Normal));
	vs_out.normalView = mat3(ViewMat) * normalize(NormalMat * (skinRotation * Normal));
	vs_out.tangent = normalize(NormalMat * (skinRotation*Tangent));
	vs_out.bitangent = normalize(NormalMat * (skinRotation * Bitangent));
	vs_out.localPos = localPos;
	vs_out.toLight = LightPosition - ModelMat[3].xyz;

	gl_Position = ProjMat * (modelView * skinnedPosition);
}
