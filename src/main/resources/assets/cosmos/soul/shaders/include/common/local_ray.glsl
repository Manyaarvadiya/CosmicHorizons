#ifndef COSMOS_COMMON_LOCAL_RAY
#define COSMOS_COMMON_LOCAL_RAY

#ifdef STAGE_VERTEX
out LocalRay {
#else
in LocalRay {
#endif
    vec3 cameraOrigin;
    vec3 fragmentPosition;
#ifdef LOCAL_RAY_SUN
    vec3 sunDirection;
#endif
} local;

#ifdef STAGE_VERTEX
void setupLocalRay(vec3 position,mat4 inverseModelView) {
    local.cameraOrigin = vec3(inverseModelView * vec4(0.0, 0.0, 0.0, 1.0));
    local.fragmentPosition = position;
}
#endif

#endif