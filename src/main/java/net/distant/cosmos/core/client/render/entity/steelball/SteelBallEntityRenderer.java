package net.distant.cosmos.core.client.render.entity.steelball;

import net.distant.cosmos.core.client.render.universe.compat.ShaderCompat;
import net.distant.cosmos.core.client.render.universe.compat.ShaderEntityQueue;
import net.distant.cosmos.core.client.render.universe.math.ModelMatrices;
import net.distant.cosmos.core.item.steelball.SteelBallType;
import net.soul.shade.api.render.soul.SoulRenderer;
import net.soul.shade.api.sampler.SoulSampler;
import net.soul.shade.api.sampler.SoulSamplerMap;
import net.soul.shade.api.shard.Shard;
import net.soul.shade.api.state.SoulBlendMode;
import net.soul.shade.api.storage.shader.core.SoulShaderStorage;
import net.soul.shade.api.storage.shard.ShardBufferStorage;
import org.joml.Vector3f;

public final class SteelBallEntityRenderer {

    private static final float SCALE = 0.375f;

    private static final Shard shard = new Shard();

    static {
        shard.setName("steel_ball_entity")
                .setCull(true)
                .setDepthMask(true)
                .setDepthTest(true)
                .setBlend(true)
                .setBlendMode(SoulBlendMode.DEFAULT);
    }

    private SteelBallEntityRenderer(){}

    public static void render(Vector3f position, Vector3f rot, SteelBallType type){
        if (ShaderCompat.isRenderingShadowPass()) return;
        if (ShaderCompat.isShaderPackInUse() && !ShaderEntityQueue.isFlushing()){
            ShaderEntityQueue.enqueueSteelBall(position, rot, type);
            return;
        }
        renderDirect(position, rot, type);
    }

    public static void renderDirect(Vector3f position, Vector3f rot, SteelBallType type){
        shard.setBuffer(ShardBufferStorage.get("cosmos", "shape/cube_normal"));
        shard.setShader(SoulShaderStorage.getShader("cosmos", "light/ball"));
        shard.setModel(ModelMatrices.at(position, rot, SCALE));
        shard.setColor(type.lightColor);
        shard.setSamplerMap(new SoulSamplerMap().set("Albedo", new SoulSampler(type.entityTexturePath())));
        SoulRenderer.render(shard);
    }
}
