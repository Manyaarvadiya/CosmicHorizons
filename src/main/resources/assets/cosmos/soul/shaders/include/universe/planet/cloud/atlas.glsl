#ifndef COSMOS_CLOUD_ATLAS
#define COSMOS_CLOUD_ATLAS

// the baked cloud field of a planet lives in its own bake fbo as 3 x 2 cube faces, each face is facePx texels wide
// (512 / 256 / 128 depending on how close the planet is, CloudBakery sizes the fbo to match), so the fbo is
// exactly 3 * facePx by 2 * facePx and atlas uv 0..1 is the whole fbo.
// every face keeps a 2 px gutter that is baked from the real direction past the edge, so the plain bilinear
// filter can cross a face edge without a seam. face order: +x -x +y -y +z -z,
// row 0 is +x -x +y, row 1 is -y +z -z. this has to match CloudBakery.java
const float CLOUD_GUTTER_PX = 2.0;
const float CLOUD_QUARTER_PI = 0.78539816;

vec3 cloudFaceDirection(int face, vec2 st) {
    if (face == 0) return vec3(1.0, st.y, st.x);
    if (face == 1) return vec3(-1.0, st.y, st.x);
    if (face == 2) return vec3(st.x, 1.0, st.y);
    if (face == 3) return vec3(st.x, -1.0, st.y);
    if (face == 4) return vec3(st.x, st.y, 1.0);
    return vec3(st.x, st.y, -1.0);
}

vec3 cloudTexelToDirection(vec2 px, float facePx) {
    int column = clamp(int(px.x / facePx), 0, 2);
    int row = clamp(int(px.y / facePx), 0, 1);
    vec2 inFace = px - vec2(float(column), float(row)) * facePx;
    vec2 spread = (inFace - CLOUD_GUTTER_PX) / (facePx - 2.0 * CLOUD_GUTTER_PX) * 2.0 - 1.0;
    return normalize(cloudFaceDirection(row * 3 + column, tan(spread * CLOUD_QUARTER_PI)));
}

vec2 cloudDirectionToAtlasUv(vec3 direction, float facePx) {
    vec3 magnitude = abs(direction);
    int face;
    vec2 st;
    if (magnitude.x >= magnitude.y && magnitude.x >= magnitude.z) {
        face = direction.x > 0.0 ? 0 : 1;
        st = vec2(direction.z, direction.y) / magnitude.x;
    } else if (magnitude.y >= magnitude.z) {
        face = direction.y > 0.0 ? 2 : 3;
        st = vec2(direction.x, direction.z) / magnitude.y;
    } else {
        face = direction.z > 0.0 ? 4 : 5;
        st = direction.xy / magnitude.z;
    }
    vec2 spread = atan(st) / CLOUD_QUARTER_PI;
    vec2 inFace = CLOUD_GUTTER_PX + (spread * 0.5 + 0.5) * (facePx - 2.0 * CLOUD_GUTTER_PX);
    vec2 tileOrigin = vec2(float(face % 3), float(face / 3)) * facePx;
    return (tileOrigin + inFace) / (vec2(3.0, 2.0) * facePx);
}

#endif
