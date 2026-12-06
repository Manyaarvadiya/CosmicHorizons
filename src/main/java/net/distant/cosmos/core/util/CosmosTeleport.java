package net.distant.cosmos.core.util;

import net.distant.cosmos.api.universe.Cosmos;
import net.distant.cosmos.api.universe.data.Body;
import net.distant.cosmos.api.universe.data.StarScape;
import net.distant.cosmos.core.registry.CosmosCommands;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix3f;
import org.joml.Vector3f;

public final class CosmosTeleport {

    private CosmosTeleport() {}

    public static StarScape findStarScape(String name) {
        String lookupName = name.replace('_', ' ');
        for (StarScape starScape : Cosmos.getAllStarScapes())
            if (starScape.name.equalsIgnoreCase(lookupName)) return starScape;
        return null;
    }

    public static CosmosCommands.ObjectInfo findObject(StarScape starScape, String name) {
        String lookupName = name.replace('_', ' ');

        for (Body body : starScape.all()) {
            if (matches(body, lookupName)) return toInfo(body);
        }
        return null;
    }

    private static boolean matches(Body body, String name) {
        if (body.name != null && body.name.equalsIgnoreCase(name)) return true;
        return body.path != null && body.path.equalsIgnoreCase(name);
    }

    private static CosmosCommands.ObjectInfo toInfo(Body body) {
        float scale = body.model.scale;
        return new CosmosCommands.ObjectInfo(
                body.name != null ? body.name : body.path,
                new Vector3f(body.model.position),
                new Vector3f(body.model.rotation),
                new Vector3f(scale, scale, scale));
    }

    public static Vec3 computeDestination(CosmosCommands.ObjectInfo targetObject,
                                          CosmosCommands.Direction direction,
                                          double distance) {
        float pitchRadians= (float) Math.toRadians(targetObject.rotation.x);
        float yawRadians = (float) Math.toRadians(-targetObject.rotation.y);
        float rollRadians = (float) Math.toRadians(-targetObject.rotation.z);

        Matrix3f rotation = new Matrix3f().rotationY(yawRadians)
                .mul(new Matrix3f().rotationX(pitchRadians))
                .mul(new Matrix3f().rotationZ(rollRadians));

        Vector3f worldDirection = rotation.transform(new Vector3f(direction.dx, direction.dy, direction.dz)).normalize();

        return new Vec3(
                targetObject.position.x + worldDirection.x * distance,
                targetObject.position.y + worldDirection.y * distance,
                targetObject.position.z + worldDirection.z * distance
        );
    }
}