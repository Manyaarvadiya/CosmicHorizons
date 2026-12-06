#ifndef COSMOS_CLOUD_PARAMS
#define COSMOS_CLOUD_PARAMS


const float CLOUD_FREQUENCY = 1.15;
// the pixel grid is 512 per unit, an octave with more than about 250 lattice cells per unit would be finer
// than the pixels and only turns into speckle (and flicker when it moves). so octaves fade out between these
const float OCTAVE_FADE_START = 150.0;
const float OCTAVE_FADE_END = 330.0;
// an octave that is left with less weight than this is dropped, the fetch costs more than it shows
const float OCTAVE_MIN_WEIGHT = 0.02;
// measured: spread of a sum of these octaves is about this * sqrt(sum w^2) / sum w
const float OCTAVE_SPREAD_FACTOR = 0.1853;

// how far the warp pushes the noise position, per axis. this is what gives the ragged wispy edges.
// keep (strength * lookup frequency * 1.5) under 1 or the warp folds the space over itself and the
// fold shows up as hard tear lines that slide through the clouds (1.2 with a 2.1x lookup did exactly that)
const float CLOUD_WARP_STRENGTH = 0.7;
const float CLOUD_WARP_SECOND_SCALE = 1.3;
// small push down so the busier octave weights dont end up with more sky covered than the old ones
const float CLOUD_SHAPE_BIAS = 0.012;

// how far the lattice z axis moves per unit of Speed * Morph * time (in base octave cells).
// 256 is the lattice period, every octave doubles z so the wrap is invisible.
// the direct shader walks z with it, the baked path turns it into the speed of the keyframe ring (below)
const float MORPH_Z_RATE = 1.2;

// baked path: the morph is a ring of 3 fields that CloudBakery bakes ONCE per planet (one per colour channel),
// keyframe k sits KEYFRAME_Z_CELLS base octave cells further along z than keyframe k - 1 (far enough that the
// lattice values under it are new ones). the shell fades from one channel into the next while the clock runs and
// wraps from the third back to the first, so nothing is ever baked again for the animation
const float KEYFRAME_Z_CELLS = 1.5;
// ring positions per unit of morph clock, the draw shader reads it in the vertex stage
const float RING_PER_CLOCK = MORPH_Z_RATE / KEYFRAME_Z_CELLS;
// mean of a baked field (0.5 minus CLOUD_SHAPE_BIAS), the fade between two fields is centred on it so the
// clouds do not thin out half way through a fade
const float KEYFRAME_MEAN = 0.488;

float shapeOf(float octaveSum, float inverseWeightSum, float contrast) {
    return clamp(0.5 + (octaveSum * inverseWeightSum - 0.5) * contrast - CLOUD_SHAPE_BIAS, 0.0, 1.0);
}

#endif
