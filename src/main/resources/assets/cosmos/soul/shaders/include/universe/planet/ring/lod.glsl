#ifndef COSMOS_RING_LOD
#define COSMOS_RING_LOD

const int RING_TIERS = 5;
// tiers that only use the 3 biggest shapes
// const bool TIER_BIG[RING_TIERS] = bool[RING_TIERS](false, false, false, false, true, false, true, false, true, true);
// const bool TIER_BIG[RING_TIERS] = bool[RING_TIERS](false, false, false, false, false, false, true, true, true, true);
const bool TIER_BIG[RING_TIERS] = bool[RING_TIERS](false, false, false, false, false);
const int SHEAR_BUCKETS = 32;

// distance metric for lod, true 3d distance now (vertical and horizontal count the same)
const float RING_HORIZONTAL_STRETCH = 1.0;
const float RING_VERTICAL_STRETCH = 1.0;

const float PX_FLOOR = 0.0058;
const float PX_ZERO_LO = 0.0003;
const float PX_ZERO_HI = 0.0006;

// share of the particles of a spot that is drawn at this on screen edge (ndc half height)
float ringKeepProbability(float edgeNdc) {
    float areaRatio = edgeNdc >= PX_FLOOR ? 1.0 : (edgeNdc / PX_FLOOR) * (edgeNdc / PX_FLOOR);
    return areaRatio * smoothstep(PX_ZERO_LO, PX_ZERO_HI, edgeNdc);
}

// per particle: 1 if it is one of the drawn ones, fading over a short band so nothing pops, thinRand is a fixed random 0..1 of the particle
float ringKeepScale(float keepProbability, float thinRand) {
    float ramped = clamp((keepProbability - thinRand) / max(0.25 * keepProbability, 1e-5), 0.0, 1.0);
    return mix(ramped, 1.0, smoothstep(0.6, 1.0, keepProbability));
}

// edge of the 5 particle shapes (fraction of the tier edge), same as SHAPES in RingParticleField after the min edge clamp.
// the 3 biggest are the only ones the outermost tier uses
const float SHAPE_EDGE[5] = float[5](0.02, 0.02, 0.03, 0.04, 0.05);

const float INNER_TIER_FADE_START = 0.15;
const float OUTER_TIER_FADE_START = 0.5;

// the dust is not a hard slab: most of it sits in a triangular layer (+-RingHeight / 2), HALO_WEIGHT of it wanders out into a soft cosine
// bell that reaches HALO_REACH * RingHeight up and down. RingLodTiers.HALO_WEIGHT / HALO_REACH have to match these
// const float HALO_WEIGHT = 0.22;
// a lot less dust floats above and below the ring and it reaches half as far
const float HALO_WEIGHT = 0.03;
// halo dust is drawn smaller than the dust inside the slab (keep in sync with particle.vsh)
const float HALO_SIZE_SCALE = 0.6;
// const float HALO_REACH = 2.6;
const float HALO_REACH = 0.6;

// 8 sample heights (in RingHeight units) through the dust column + their weights, quantiles of the layer above: 4 for the core, 4 for the bell
const int COLUMN_NODES = 8;
const float COLUMN_NODE_Y[COLUMN_NODES] = float[COLUMN_NODES](-0.25, -0.067, 0.067, 0.25, -0.540 * HALO_REACH, -0.161 * HALO_REACH, 0.161 * HALO_REACH, 0.540 * HALO_REACH);
const float COLUMN_NODE_WEIGHT[COLUMN_NODES] = float[COLUMN_NODES](
    (1.0 - HALO_WEIGHT) * 0.25, (1.0 - HALO_WEIGHT) * 0.25, (1.0 - HALO_WEIGHT) * 0.25, (1.0 - HALO_WEIGHT) * 0.25,
    HALO_WEIGHT * 0.25, HALO_WEIGHT * 0.25, HALO_WEIGHT * 0.25, HALO_WEIGHT * 0.25);

// the ring texture is a horizontal gradient, its top mip is the mean alpha (one tap, the loops were 10)
float ringMeanAlphaFromMip(sampler2D ringTexture) {
    return textureLod(ringTexture, vec2(0.5), 16.0).a;
}

const float GATE_LOOSE_LO = 0.0125;
const float GATE_LOOSE_HI = 0.075;
const float STRICT_MEAN_LO = 0.1;
const float STRICT_MEAN_HI = 0.25;
const float STRICT_ALPHA_MIN = 0.08;
const float STRICT_ALPHA_FULL = 0.35;

float ringStretchedDist(vec2 horizontalOffset, float verticalOffset) {
    return length(vec2(length(horizontalOffset) * RING_HORIZONTAL_STRETCH, verticalOffset * RING_VERTICAL_STRETCH));
}

// 1 inside the window, 0 at the reach of the tier. the outermost tier starts fading early so it melts into the disc
float tierWindowFade(float tierDist, float tierReach, bool outermost) {
    float fadeStart = outermost ? OUTER_TIER_FADE_START : INNER_TIER_FADE_START;
    return 1.0 - smoothstep(fadeStart * tierReach, tierReach, tierDist);
}

float ringParticleStrictness(float meanAlpha) {
    return smoothstep(STRICT_MEAN_LO, STRICT_MEAN_HI, meanAlpha);
}


const float DENSITY_REF_ALPHA = 0.98;
// (138 had a gate that was a size, but flat.fsh counted it as a density, so on faint parts the sheet was taken away for dust that was not
// there). now the dust AREA is picked from the texture alpha, the same number in both shaders. a dust column of optical depth tau seen at SIN covers
// 1 - exp(-tau * area / sin), the sheet shows alpha, so area = -ln(1 - alpha) * sin / tau makes the dust cover exactly the alpha (total opacity = alpha at
// every distance, bright or faint). DUST_TAU_REF is the tau of the full tiers (RingLodTiers.TARGET_TAU), DUST_SIN is SIN_ASSUMED in flat.fsh.
// lower DUST_TAU_REF = bigger dust, a bit more cover than the texture up close
const float DUST_TAU_REF = 1.8;
const float DUST_SIN = 0.45;
const float DUST_ALPHA_LO = 0.03;
const float DUST_ALPHA_HI = 0.07;
float ringSmooth(float x) {
    return x * x * (3.0 - 2.0 * x);
}
// inverse of ringSmooth on 0..1
float ringSmoothInverse(float y) {
    return 0.5 - sin(asin(clamp(1.0 - 2.0 * y, -1.0, 1.0)) / 3.0);
}
// share of the full dust area that belongs at a texture alpha (0 below DUST_ALPHA_LO, no dust in the gaps)
float ringDustArea(float texAlpha) {
    float need = clamp(-log(1.0 - min(texAlpha, 0.999)) * DUST_SIN / DUST_TAU_REF, 0.0, 1.0);
    return need * smoothstep(DUST_ALPHA_LO, DUST_ALPHA_HI, texAlpha);
}
// the size gate that gives that area (size scale s, area s * s, and the vertex shader runs the scale through ringSmooth)
float ringLooseDensity(float texAlpha) {
    return ringSmoothInverse(sqrt(ringDustArea(texAlpha)));
}
// the dust of a loose ring is the size above, kept so particle.vsh stays as it was in 137
float ringLooseSize(float texAlpha, float strictness) {
    return 1.0;
}

// what the vertex shader uses: the loose part is the gate above (patternRand is not needed), the strict part is the size gate of saturn
float ringParticleGateThinned(float texAlpha, float strictness, float patternRand) {
    float looseGate = ringLooseDensity(texAlpha);
    float strictGate = smoothstep(STRICT_ALPHA_MIN, STRICT_ALPHA_FULL, texAlpha);
    return mix(looseGate, strictGate, strictness);
}

// the dust AREA at this texture alpha for the disc shader (flat.fsh), what the particles of the vertex shader cover with their sizes
float ringParticleGateExpected(float texAlpha, float strictness) {
    float strictSize = ringSmooth(smoothstep(STRICT_ALPHA_MIN, STRICT_ALPHA_FULL, texAlpha));
    return mix(ringDustArea(texAlpha), strictSize * strictSize, strictness);
}

float ringParticleGate(float texAlpha, float strictness) {
    float looseGate = smoothstep(GATE_LOOSE_LO, GATE_LOOSE_HI, texAlpha * 1.25);
    float strictGate = smoothstep(STRICT_ALPHA_MIN, STRICT_ALPHA_FULL, texAlpha);
    return mix(looseGate, strictGate, strictness);
}

const float PARTICLE_SHAPE_EDGE = 0.0361;
const float TIER_SAMPLE_EDGE = 0.0361;
const float TIER_SAMPLE_EDGE_BIG = 0.0366;
float ringTierResolved(float tierDist, float viewDepth, float tierReach, bool bigOnly, float edgeBase, float projScale, float textureGate) {
    float windowFade = tierWindowFade(tierDist, tierReach, bigOnly);
    if(windowFade <= 0.0) return 0.0;
    float shapeEdge = bigOnly ? TIER_SAMPLE_EDGE_BIG : TIER_SAMPLE_EDGE;
    float sizeScale = windowFade * smoothstep(PX_ZERO_LO, PX_ZERO_HI, edgeBase * shapeEdge * projScale / max(viewDepth, 1e-3)) * textureGate;
    sizeScale = sizeScale * sizeScale * (3.0 - 2.0 * sizeScale);
    return sizeScale * sizeScale;
}
// (old 5 shape version)
// float ringTierResolved(float dist, float depth, float reach, bool bigOnly, float edgeBase, float projScale, float gate) {
//     float fade = tierWindowFade(dist, reach, bigOnly);
//     if(fade <= 0.0) return 0.0;
//     float areaSum = 0.0;
//     float resolved = 0.0;
//     for(int s = bigOnly ? 2 : 0; s < 5; s++) {
//         float edge = SHAPE_EDGE[s];
//         float scale = fade * smoothstep(PX_ZERO_LO, PX_ZERO_HI, edgeBase * edge * projScale / max(depth, 1e-3)) * gate;
//         scale = scale * scale * (3.0 - 2.0 * scale);
//         areaSum += edge * edge;
//         resolved += edge * edge * scale * scale;
//     }
//     return resolved / areaSum;
// }

// average of clamp((presence - 0.7 * pop) / 0.3, 0, 1) over pop in 0..1, the way particle.vsh lets particles in
float ringPresenceFraction(float presence) {
    float p = clamp(presence, 0.0, 1.0);
    if (p < 0.3) return p * p / 0.42;
    if (p < 0.7) return (p - 0.3) / 0.7 + 0.2142857;
    return 1.0 - 2.38 * (1.0 - p) * (1.0 - p);
}

#endif
