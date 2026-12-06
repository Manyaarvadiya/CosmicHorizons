#ifndef COSMOS_SURFACE_MATERIAL
#define COSMOS_SURFACE_MATERIAL
struct Material {
    bool Night;
    bool Emissive;
    bool Specular;

    float AmbientStrength;
    float SpecularStrength;
    float Shininess;
};

struct Emission {
    bool Night;
    bool Day;
    float Strength;
};

uniform Material Mat;
uniform Emission Bloom;

#endif