package net.distant.cosmos.api.universe.light;

public interface LightWorld {

    int minSection();

    int sectionCount();

    boolean isChunkLoaded(int chunkX, int chunkZ);

    SectionOpacity section(int chunkX, int sectionY, int chunkZ);
    void requestRemesh(int sectionX, int sectionY, int sectionZ);
}
