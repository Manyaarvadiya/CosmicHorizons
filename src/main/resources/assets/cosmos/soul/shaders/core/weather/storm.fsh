// got rid of sky mrt to use additive blending like jamiscus told
#version 400 core
#include "shade:soul"

in VERTEX_OUT {
	vec2 uv;
	vec3 normal;
	vec3 view;
	float height;
} frag_in;

layout(location = 0) out vec4 fragColor;
layout(location = 2) out vec4 fragBloom;

uniform sampler2D Noise;
uniform bool Layer;
uniform float Reach;
uniform float Strike;
uniform float Seed;
uniform float Appear;
uniform float Dust;
uniform vec3 Sky;
uniform vec3 LightDir;
uniform vec3 LightColor;
uniform vec3 BaseColor;
uniform float Alpha;
uniform float FlashChance;
uniform vec3 FlashColor;
uniform vec3 Ground;

const float FLASH_PEAK = 0.55;
const float SLOT_LEN = 6.5;
const float STRIKE_DUR = 2.2;
const float BAND_HEIGHT = 0.13;
const float BAND_WIDTH = 0.16;
const float EDGE_SOFTNESS=0.55;
const int BOLT_LAYERS = 3;
const float WIDE_CHANCE = 0.22;
const float WIDE_PEAK = 0.8;

const float AMBIENT = 0.2;
const float TOP_FADE_START = 0.94;
const float TIP_FADE_START = 0.0;
const float TIP_FADE_END = 0.12;
const float SKY_START = 0.7;
const float SKY_STRENGTH = 0.75;
const float SKIRT_HEIGHT = 0.12;
const float STREAKS = 9.0;
const float SPIRAL = 6.0;
const float TAU = 6.2831853;
const float TOUCH_START= 0.94;
const float TOUCH_END = 0.995;


float diffuse(vec3 normal){
	return max(dot(normal, normalize(-LightDir)), 0.0);
}

float light(vec3 normal) {
	return AMBIENT+(1.0 - AMBIENT) * diffuse(normal);
}
float topFade(float heightT) {
	return 1.0 - smoothstep(TOP_FADE_START, 1.0, heightT);
}

float tipFade(float heightT) {
	return smoothstep(TIP_FADE_START, TIP_FADE_END, heightT);
}

float streaks(vec2 uv, float heightT) {
	float spiral = uv.x*STREAKS + heightT * SPIRAL;
	return 0.82 + 0.18*sin(spiral * TAU);
}

// hash of the float bits, lowbias32 style
float hash(float seedVal) {
	uint hashBits = floatBitsToUint(seedVal);
	hashBits ^= hashBits >> 16u;
	hashBits *= 0x7feb352du;
	hashBits ^= hashBits >> 15u;
	hashBits *= 0x846ca68bu;
	hashBits ^= hashBits >> 16u;
	return float(hashBits)/4294967296.0;
}

float strikeEnvelope(float life) {
	float attack = smoothstep(0.0, 0.3, life);
	float decay = 1.0-smoothstep(0.45, 1.0, life);
	return attack * decay;
}

// distance arround the u seam, 0..0.5
float wrapDist(float uCoordinate, float centerU) {
	float seamDiff= fract(uCoordinate - centerU);
	return min(seamDiff, 1.0 - seamDiff);
}

float flashLayer(float time, float heightT, float uCoordinateX, float noiseSample, int layer) {
	float layerIdx=float(layer);
	float slotLen = SLOT_LEN * (0.45 + 0.3 * layerIdx);
	float duration = STRIKE_DUR * (1.0 - 0.2 * layerIdx);
	float shiftedTime = time + Seed * 4.7 + layerIdx * 9.13;
	float slotKey = floor(shiftedTime / slotLen) + Seed * 17.0 + layerIdx * 101.0;

	if (hash(slotKey + 0.123) > FlashChance * (1.0 - 0.25 * layerIdx)) return 0.0;

	float strikeAt = hash(slotKey + 5.711) * (1.0 - duration / slotLen);
	float strikeT = (fract(shiftedTime / slotLen) - strikeAt)*(slotLen / duration);
	if (strikeT < 0.0 || strikeT > 1.0) return 0.0;

	float centerH = hash(slotKey + 11.91);
	float centerU = hash(slotKey + 23.47);
	float distH = abs(heightT - centerH) / (BAND_HEIGHT * (0.7 + hash(slotKey+31.3)));
	float distU =wrapDist(uCoordinateX, centerU) / (BAND_WIDTH * (0.7 + hash(slotKey + 41.9)));

	float falloffH=1.0 - smoothstep(1.0-EDGE_SOFTNESS, 1.0, distH);
	float falloffU = 1.0 - smoothstep(1.0 - EDGE_SOFTNESS, 1.0, distU);
	float flashShape = falloffH * falloffU;
	float widePeak = smoothstep(0.35, 0.95, heightT) * WIDE_PEAK;
	flashShape = hash(slotKey + 3.77) < WIDE_CHANCE ? max(flashShape, widePeak) : flashShape;
	if (flashShape <= 0.0) { return 0.0; }
	return flashShape * mix(0.55, 1.0, noiseSample)*strikeEnvelope(strikeT)*FLASH_PEAK;
}

float lightningGlow(float time, float heightT, float uCoordinateX, float noiseSample) {
	if (FlashChance <= 0.0) { return 0.0; }

	float glow = 0.0;
	for (int layer = 0; layer < BOLT_LAYERS; layer++)
		glow = max(glow, flashLayer(time, heightT, uCoordinateX, noiseSample, layer));
	return glow;
}

void main() {
	float heightT=frag_in.height;
	float stormTime = float(SoulGame.Time);
	float fadeAmount = topFade(heightT) * tipFade(heightT);
	float daylight = 0.9 - SoulGame.StarLevel;

	float coarseNoise = texture(Noise, vec2(frag_in.uv.x + Seed * 0.137, frag_in.uv.y + stormTime / 50.0)).r;
	float fineNoise= texture(Noise,vec2(frag_in.uv.x * 3.0 + Seed, frag_in.uv.y * 2.0 + stormTime / 18.0)).r;
	float density = mix(coarseNoise, fineNoise, 0.35);

	if (!Layer) {
		// per pixel hash on top so the cutout edge is dithered
		float cutoff = smoothstep(0.3,0.7, density) * 0.85 + hash(gl_FragCoord.x * 0.37 + gl_FragCoord.y * 1.71) * 0.15;
		if(cutoff > topFade(heightT) * Appear) discard;
	}

	vec3 normal = normalize(frag_in.normal);
	float facing=abs(dot(normal, normalize(-frag_in.view)));

	vec3 litRgb=BaseColor * LightColor * light(normal);
	vec3 stormColor = vec3(density * daylight*streaks(frag_in.uv, heightT)) * litRgb;

	float touch = smoothstep(TOUCH_START, TOUCH_END, Reach);
	vec3 dust = Ground * BaseColor * LightColor * daylight * (0.6 + density * 0.8);
	float skirt = (1.0 - smoothstep(0.0, SKIRT_HEIGHT,heightT)) * touch;
	stormColor= mix(stormColor, dust,skirt * 0.75 * Dust);
	stormColor = mix(stormColor,dust, (1.0 - tipFade(heightT)) * touch);
	stormColor =mix(stormColor, Sky, smoothstep(SKY_START, 1.0, heightT) * SKY_STRENGTH);

	float flashAmt = max(lightningGlow(stormTime, heightT, frag_in.uv.x, coarseNoise),Strike * FLASH_PEAK*coarseNoise);
	stormColor = mix(stormColor, FlashColor, clamp(flashAmt, 0.0, 1.0));

	float rimMul = mix(0.55, 1.0, smoothstep(0.0, 0.6, facing));
	float bodyAlpha = density * Alpha * rimMul;
	bodyAlpha = mix(bodyAlpha, Alpha, skirt * 0.5 * Dust);

	fragBloom = vec4(FlashColor * flashAmt * 0.6*fadeAmount, Layer ? fadeAmount : tipFade(heightT));
	fragColor = Layer ? vec4(stormColor, bodyAlpha * fadeAmount*Appear) : vec4(stormColor, tipFade(heightT));
}
