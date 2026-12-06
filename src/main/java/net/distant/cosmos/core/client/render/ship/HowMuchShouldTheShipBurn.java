package net.distant.cosmos.core.client.render.ship;

import net.distant.cosmos.api.universe.Cosmos;
import net.distant.cosmos.api.universe.data.Body;
import net.distant.cosmos.api.universe.data.StarScape;
import net.distant.cosmos.api.universe.data.object.Planet;
import net.distant.cosmos.core.entity.ship.Spaceship;
import net.distant.cosmos.core.universe.PlanetEntry;
import net.distant.cosmos.core.universe.PlanetFrame;
import net.minecraft.util.Mth;
import org.joml.Vector3f;

final class HowMuchShouldTheShipBurn {

    private static final float NEAR_FACTOR = 1.5F;
    // blocks per tick
    private static final float SPEED_FROM = 0.2F;
    private static final float SPEED_FULL = 0.9F;
    // fractions of the escape height, the top of the burn band
    private static final float TOP_EDGE = 1.0F;
    private static final float TOP_FULL = 0.9F;
    // bottom of the band is in dimension blocks, the burn runs down to 300 and is hard off under it
    static final float LOW_ZERO_BLOCKS=300.0F;
    private static final float LOW_FULL_BLOCKS = 330.0F;
    // planet look is full under the first fraction and gone at the second, which is where the handoff to space happens
    private static final float LOOK_FULL_BELOW = 0.4F;
    private static final float LOOK_GONE_AT = 1.0F;
    // tiny escape heights would push the cutoff above the top of the band
    private static final float LOW_ZERO_MAX = 0.6F;
    private static final float LOW_FULL_MAX = 0.8F;

    record AirUpThere(float depth, float escape) {
    }

    private HowMuchShouldTheShipBurn() {
    }

    // height as a fraction of the escape height plus that escape height in blocks. in space the fraction comes from the distance to the planet, in the dimension its just y, so the number carries over the handoff
    static AirUpThere airOf(Spaceship spaceship) {
        return airAt(spaceship, true);
    }

    // 1 down in a planet dimension, 0 out in space, same height fraction as the burn so it fades in on the way up and back on the way down
    static float planetLook(Spaceship spaceship) {
        String dimensionId = spaceship.level().dimension().location().toString();
        StarScape starScape = Cosmos.findStarScapeByDimension(dimensionId);

        if (starScape == null) return 0.0F;

        AirUpThere air = airAt(spaceship, false);

        // no usable height: space dimension with no planet close by is space, a body dimension with no escape height cant blend so it stays planet
        if (air == null) return dimensionId.equals(starScape.dimensionId) ? 0.0F : 1.0F;

        return 1.0F - FadeBetween.smooth(LOOK_FULL_BELOW, LOOK_GONE_AT, air.depth());
    }

    // the look cares about every body, the burn only about the ones with an atmosphere
    private static AirUpThere airAt(Spaceship spaceship, boolean onlyBurning) {
        String dimensionId=spaceship.level().dimension().location().toString();
        StarScape starScape = Cosmos.findStarScapeByDimension(dimensionId);

        if (starScape == null) return null;

        if(dimensionId.equals(starScape.dimensionId)) {
            Vector3f shipPosition = spaceship.position().toVector3f();
            Planet planet = PlanetEntry.findNear(starScape, shipPosition, NEAR_FACTOR);

            if (planet == null || (onlyBurning && !burns(planet)) || planet.dimensionEscapeRadius <= 0.0F) return null;

            float surface = PlanetEntry.surfaceRadius(planet);
            float span = PlanetEntry.escapeRadius(planet) - surface;
            if(span <= 1.0F) return null;

            return new AirUpThere((PlanetFrame.reach(planet, shipPosition) - surface) / span, planet.dimensionEscapeRadius);
        }

        Body body = Cosmos.findBodyByDimension(dimensionId);

        if (body == null || (onlyBurning && !burns(body)) || body.dimensionEscapeRadius <= 0.0F){
            return null;
        }

        return new AirUpThere((float) (spaceship.getY() / body.dimensionEscapeRadius), body.dimensionEscapeRadius);
    }

    // only bodies that have a sky atmosphere burn, a planet with just the space side atmosphere layer doesnt count
    private static boolean burns(Body body){
        return body.hasSky() && body.sky.hasAtmosphere();
    }

    static float targetOf(AirUpThere air, float speed) {
        if (air == null) return 0.0F;

        float lowZero = Math.min(LOW_ZERO_BLOCKS / air.escape, LOW_ZERO_MAX);
        float lowFull = Math.max(Math.min(LOW_FULL_BLOCKS / air.escape, LOW_FULL_MAX), lowZero + 0.05F);

        float band = FadeBetween.smooth(TOP_EDGE, TOP_FULL, air.depth) * FadeBetween.smooth(lowZero, lowFull, air.depth);

        return band * FadeBetween.smooth(SPEED_FROM, SPEED_FULL, speed);
    }
}
