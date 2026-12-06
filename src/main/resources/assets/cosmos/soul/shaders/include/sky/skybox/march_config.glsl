#ifndef COSMOS_SKYBOX_GALAXY_MARCH_CONFIG
#define COSMOS_SKYBOX_GALAXY_MARCH_CONFIG

#ifdef SKYBOX_TWISTED
const int marchSteps = 14;
const float stepSize = 0.03;
const float contribution=0.0027;
const float exitThreshold = 0.26;
#else
const int marchSteps = 10;
const float stepSize = 0.1;
const float contribution = 0.008;
const float exitThreshold = 0.13;
#endif

#endif
