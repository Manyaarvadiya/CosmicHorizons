package net.distant.cosmos.core.client.render.universe.skybox;

import net.soul.shade.api.uniform.SoulUniformArray;
import net.soul.shade.api.uniform.SoulUniformMap;
import net.soul.shade.api.uniform.SoulUniformType;
import org.joml.Vector3f;

final class StarUniformUploader {

    private final SoulUniformArray starStartDir =
            new SoulUniformArray(SoulUniformType.VEC3, ShootingStarCalculator.MAX_STARS);

    private final SoulUniformArray starTangentDir =
            new SoulUniformArray(SoulUniformType.VEC3, ShootingStarCalculator.MAX_STARS);

    private final SoulUniformArray starTravelLen =
            new SoulUniformArray(SoulUniformType.FLOAT, ShootingStarCalculator.MAX_STARS);

    private final SoulUniformArray starU =
            new SoulUniformArray(SoulUniformType.FLOAT, ShootingStarCalculator.MAX_STARS);

    void upload(SoulUniformMap uniforms, int count, Vector3f[] starts,
                Vector3f[] tangents, float[] lengths, float[] progress) {

        for(int i = 0; i < count; i++) {
            starStartDir.set(i, starts[i]);
            starTangentDir.set(i, tangents[i]);
            starTravelLen.set(i, lengths[i]);
            starU.set(i, progress[i]);
        }

        uniforms.setInt("StarCount", count);
        uniforms.setVec3Array("StarStartDir", starStartDir);
        uniforms.setVec3Array("StarTangentDir", starTangentDir);
        uniforms.setFloatArray("StarTravelLen", starTravelLen);
        uniforms.setFloatArray("StarU", starU);
    }
}
