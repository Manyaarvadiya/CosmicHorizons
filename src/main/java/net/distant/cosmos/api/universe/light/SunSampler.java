package net.distant.cosmos.api.universe.light;
@FunctionalInterface
public interface SunSampler {

    float incoming(int blockX, int blockY, int blockZ);
}
