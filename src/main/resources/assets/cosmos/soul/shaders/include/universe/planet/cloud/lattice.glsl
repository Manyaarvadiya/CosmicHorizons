#ifndef COSMOS_CLOUD_LATTICE
#define COSMOS_CLOUD_LATTICE

// the old hash() lattice, baked once by tools/bake_cloud_lattice.py. repeats, so nothing to cut on
uniform sampler2D CloudLattice;

const float LATTICE_PX = 256.0;
// lattice point (x, y, z) sits at texel (x + 37 z, y + 128 z), g / a hold slice z + 1 of r / b
const vec2 SLICE_SHIFT = vec2(37.0, 128.0);

const mat3 OCTAVE_MAP_1 = mat3(0.0497040, 1.8256650, -0.8151540, 1.8643280, -0.3369210, -0.6409090, -0.7223640, -0.7439290, -1.7101930);
const vec3 OCTAVE_SHIFT_1 = vec3(31.100000, 17.500000, 4.700000);
const mat3 OCTAVE_MAP_2 = mat3(1.8358288, -3.3101583, -1.2932808, -3.3276295, -1.0900808, -1.9335462, 1.2476407, 1.9633057, -3.2540482);
const vec3 OCTAVE_SHIFT_2 = vec3(-32.484178, -18.082930, 65.194086);
const mat3 OCTAVE_MAP_3 = mat3(1.0576609, -0.4433136, 7.9173725, 5.9835801, -5.1969180, -1.0903207, 5.2036666, 6.0659297, -0.3554979);
const vec3 OCTAVE_SHIFT_3 = vec3(-45.926892, -99.592202, -12.928389);
const mat3 OCTAVE_MAP_4 = mat3(-12.7087579, -4.3486015, 8.6934971, -8.9827969, -0.2139975, -13.2387198, 3.7143961, -15.3962303, -2.2714372);
const vec3 OCTAVE_SHIFT_4 = vec3(-49.612727, 237.414112, -32.778374);
const mat3 OCTAVE_MAP_5 = mat3(24.1114916, -17.2382284, 12.0614377, 1.6478350, 19.8363474, 25.0560199, -20.9742702, -18.2582263, 15.8340636);
const vec3 OCTAVE_SHIFT_5 = vec3(293.520465, 382.703283, -147.321618);

// 3d value noise in ONE fetch (before: 8 hashes + 7 lerps). x = field A, y = field B, both 0..1
vec2 latticeNoise(vec3 point) {
    // the lattice repeats every 256 on all three axes, wrapping first keeps the texel numbers small enough for float
    vec3 cellCorner = mod(floor(point), 256.0);
    vec3 blendFrac = fract(point);
    // smoothstep written out, the fade is done here so the hardware only has to do plain bilinear
    blendFrac *= blendFrac * (3.0 - 2.0 * blendFrac);
    // wrapped again after the slice shift (the texture repeats anyway) so the bilinear weights keep their precision at high z
    vec2 texel = mod(cellCorner.xy + SLICE_SHIFT * cellCorner.z, LATTICE_PX) + blendFrac.xy + 0.5;
    vec4 slices = textureLod(CloudLattice, texel / LATTICE_PX, 0.0);
    return mix(slices.rb, slices.ga, blendFrac.z);
}

// same noise, but four texelFetch and the wrap done by hand. the bake runs as a post effect where the
// wrap / filter state of the sampler is not ours, this way it does not matter (texelFetch ignores both)
vec2 latticeNoiseExact(vec3 point) {
    vec3 cellCorner = mod(floor(point), 256.0);
    vec3 blendFrac = fract(point);
    blendFrac *= blendFrac * (3.0 - 2.0 * blendFrac);
    ivec2 corner = ivec2(mod(cellCorner.xy + SLICE_SHIFT * cellCorner.z, LATTICE_PX));
    vec4 lowLeft = texelFetch(CloudLattice, corner & 255, 0);
    vec4 lowRight = texelFetch(CloudLattice, (corner + ivec2(1, 0)) & 255, 0);
    vec4 highLeft = texelFetch(CloudLattice, (corner + ivec2(0, 1)) & 255, 0);
    vec4 highRight = texelFetch(CloudLattice, (corner + ivec2(1, 1)) & 255, 0);
    vec4 slices = mix(mix(lowLeft, lowRight, blendFrac.x), mix(highLeft, highRight, blendFrac.x), blendFrac.y);
    return mix(slices.rb, slices.ga, blendFrac.z);
}

#endif
