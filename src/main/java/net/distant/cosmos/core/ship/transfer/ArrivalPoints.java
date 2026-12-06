package net.distant.cosmos.core.ship.transfer;

import net.distant.cosmos.api.universe.data.Body;
import net.distant.cosmos.api.universe.data.StarScape;
import net.distant.cosmos.api.universe.data.object.Planet;
import net.distant.cosmos.core.universe.PlanetEntry;
import net.distant.cosmos.core.universe.PlanetFrame;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;
import org.joml.Vector3f;

public final class ArrivalPoints {

    private ArrivalPoints(){}

    private static final double SPACE_CLEARANCE = 250.0D;
    private static final double ESCAPE_MAX_FRACTION = 1.2D;
    private static final float EXIT_RING = 1.8F;
    private static final float EXIT_MARGIN = 24.0F;

    public static Vec3 arrival(Planet planet, ServerLevel target){
        return new Vec3(0.0D, PlanetEntry.arrivalHeight(planet), 0.0D);
    }
    public static Vector3f sunDirection(StarScape system,Body body) {
        Vector3f direction = new Vector3f(0.0F, 1.0F, 0.0F);

        if(system.stars().isEmpty()){
            return direction;
        }

        Vector3f toSun = new Vector3f(system.stars().get(0).model.position).sub(body.model.position);

        return toSun.lengthSquared() < 1.0E-6F ? direction : toSun.normalize();
    }

    public static Vec3 spaceArrival(StarScape system, Body body) {
        return spaceArrival(system, body, body.dimensionEscapeRadius);
    }

    public static Vec3 spaceArrival(StarScape system, Body body, double height) {
        Vector3f direction = sunDirection(system, body);
        Vector3f center = body.model.position;
        double reach = body.model.scale / 2.0D + SPACE_CLEARANCE;

        if (body instanceof Planet planet){
            double surface = PlanetEntry.surfaceRadius(planet);
            double span = Math.max(PlanetEntry.escapeRadius(planet) - surface, 1.0D);
            double fraction = planet.dimensionEscapeRadius > 0.0F ? height / planet.dimensionEscapeRadius : 1.0D;

            reach=surface + span * Mth.clamp(fraction, 1.0D, ESCAPE_MAX_FRACTION);

            if(PlanetFrame.cubical()) {
                Vector3f local = PlanetFrame.local(planet, new Vector3f(center).add(direction));
                float axisReach = Math.max(Math.abs(local.x), Math.max(Math.abs(local.y), Math.abs(local.z)));
                reach /= Math.max(axisReach, 1.0E-3F);
            }
        }
        return new Vec3(center.x + direction.x * reach, center.y + direction.y * reach, center.z + direction.z * reach);
    }

    public static Vec3 spaceExit(StarScape system, Body body){
        Vec3 base=spaceArrival(system, body);

        if (!(body instanceof Planet planet)) return base;
        Vector3f direction= sunDirection(system, body);
        Vector3f center = planet.model.position;
        float entry = PlanetEntry.entryRadius(planet);
        float step = Math.max(8.0F,entry * 0.01F);
        float limit = entry * EXIT_RING;
        float reach = (float) base.distanceTo(new Vec3(center.x, center.y, center.z));
        Vector3f point = new Vector3f();

        // marches out along the sun direction until were outside the planet box, then adds a margin so you dont pop out inside it
        while(reach < limit){
            point.set(center).fma(reach, direction);

            if(!PlanetEntry.inside(planet, point, false) && !PlanetEntry.inside(planet, point, true)) {
                break;
            }

            reach += step;
        }

        reach += EXIT_MARGIN;

        return new Vec3(center.x + direction.x * reach, center.y + direction.y * reach, center.z + direction.z * reach);
    }

    public static Quaternionf landingAlignment(Planet planet, Vec3 shipPosition, int faceIndex) {
        Vector3f point = new Vector3f((float) shipPosition.x, (float) shipPosition.y, (float) shipPosition.z);

        return PlanetFrame.alignment(planet, point, PlanetFrame.Face.of(faceIndex));
    }

    // the other way around, world up to the sun direction
    public static Quaternionf spaceAlignment(StarScape system, Body body) {
        Vector3f direction = sunDirection(system, body);

        return new Quaternionf().rotationTo(0.0F, 1.0F, 0.0F, direction.x, direction.y, direction.z);
    }
}
