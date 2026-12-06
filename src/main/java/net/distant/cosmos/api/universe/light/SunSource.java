package net.distant.cosmos.api.universe.light;
public interface SunSource {

    boolean isEnabled();

    void resolve(double originX, double originY, double originZ, SunState output);
}
