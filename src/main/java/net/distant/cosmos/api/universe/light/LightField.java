package net.distant.cosmos.api.universe.light;

import net.distant.cosmos.api.universe.light.engine.storage.LightCursor;

public interface LightField {

    float directionX();
    float directionY();
    float directionZ();

    int level(int blockX, int blockY, int blockZ);

    // cursor version is for lots of lookups in a row
    int level(int blockX, int blockY, int blockZ,LightCursor cursor);
    int incoming(int blockX, int blockY, int blockZ);
}
