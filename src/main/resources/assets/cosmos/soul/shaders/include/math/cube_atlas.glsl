#ifndef COSMOS_MATH_CUBE_ATLAS
#define COSMOS_MATH_CUBE_ATLAS

vec3 cubeFaceDirection(int faceIndex, vec2 uv) {
    vec3 faceVec;
    if (faceIndex == 0) faceVec = vec3( 1.0, -uv.y, -uv.x);
    else if (faceIndex == 1) faceVec =vec3(-1.0, -uv.y, uv.x);
    else if (faceIndex == 2) faceVec = vec3( uv.x, 1.0, uv.y);
    else if (faceIndex == 3) faceVec = vec3( uv.x, -1.0, -uv.y);
    else if (faceIndex == 4) faceVec = vec3( uv.x, -uv.y, 1.0);
    else faceVec = vec3(-uv.x, -uv.y, -1.0);
    // flipped at the end, so this is the direction opposite to the face vector
    return normalize(-faceVec);
}

vec3 atlasToDirection(vec2 atlasUV) {
    int atlasCol = int(floor(atlasUV.x*3.0));
    int atlasRow = int(floor(atlasUV.y * 2.0));
    atlasCol = clamp(atlasCol, 0, 2);
    atlasRow = clamp(atlasRow, 0, 1);

    vec2 cellUV;
    cellUV.x = fract(atlasUV.x*3.0);
    cellUV.y = fract(atlasUV.y*2.0);

    vec2 faceCoord;
    faceCoord.x = cellUV.x * 2.0 - 1.0;
    faceCoord.y = 1.0 - cellUV.y*2.0;

    // atlas is 3 wide 2 tall, bottom row goes 4 5 3 not 3 4 5
    int faceIndex;
    if (atlasRow == 0) {
        if (atlasCol == 0) faceIndex = 0;
        else if (atlasCol == 1) faceIndex = 1;
        else faceIndex = 2;
    } else {
        if (atlasCol == 0) faceIndex = 4;
        else if (atlasCol == 1) faceIndex = 5;
        else faceIndex = 3;
    }

    return cubeFaceDirection(faceIndex, faceCoord);
}

#endif