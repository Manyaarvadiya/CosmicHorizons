package net.distant.cosmos.core.client.render.universe.skybox;

import net.distant.cosmos.api.universe.data.sky.Skybox;
import net.minecraft.world.phys.Vec3;

import java.util.Random;

public final class SkyboxOrientation {

    private SkyboxOrientation() {}

    public static Vec3 of(Skybox skybox) {
        if(skybox.type == Skybox.Type.TEXTURE && skybox.textureRotation != null){
            return new Vec3(skybox.textureRotation.x, skybox.textureRotation.y, skybox.textureRotation.z);
        }
        return forSeed(skybox.seed);
    }

    private static Vec3 forSeed(long seed){
        // seed 0 gets one fixed tilt, other seeds get a random tilt made from the seed so its
        // the same every time
        if(seed == 0) return new Vec3(0, 135, -23);
        Random rng = new Random(seed);
        return new Vec3(
                (rng.nextFloat() - 0.5f) * 60f,
                rng.nextFloat() * 360f,
                (rng.nextFloat() - 0.5f)*90f);
    }
}