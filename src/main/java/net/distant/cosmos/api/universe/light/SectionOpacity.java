package net.distant.cosmos.api.universe.light;

public interface SectionOpacity {

    boolean isEmpty();
    boolean isFullyOpaque();

    boolean hasOccluders();

    int opacityAt(int localX, int localY, int localZ);
}
