#ifndef COSMOS_SKYBOX_GALAXY_PARAMS
#define COSMOS_SKYBOX_GALAXY_PARAMS

uniform bool Custom;
uniform vec3 CoreColor;
uniform vec3 MiddleColor;
uniform vec3 EdgeColor;

#ifdef SKYBOX_QUASAR
uniform vec3 QuasarColor;
#else
uniform float Distance;
#endif

const float defaultDistance = 0.47;
const vec3 defaultCoreColor = vec3(1.0, 0.98, 0.9);
const vec3 defaultMiddleColor = vec3(0.74, 0.65, 0.8);
const vec3 defaultEdgeColor = vec3(0.25, 0.35, 0.6);

#ifdef SKYBOX_QUASAR
const vec3 defaultQuasarColor = vec3(0.557, 0.5, 0.6);
#endif

#endif
