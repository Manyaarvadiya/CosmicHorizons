package net.distant.cosmos.core.client.render.entity.blastcharge;

import net.distant.cosmos.core.client.render.universe.compat.ShaderCompat;
import net.distant.cosmos.core.client.render.universe.compat.ShaderEntityQueue;
import net.distant.cosmos.core.client.render.universe.math.ModelMatrices;
import net.soul.shade.api.render.soul.SoulRenderer;
import net.soul.shade.api.sampler.SoulSampler;
import net.soul.shade.api.sampler.SoulSamplerMap;
import net.soul.shade.api.shard.Shard;
import net.soul.shade.api.state.SoulBlendMode;
import net.soul.shade.api.storage.shader.core.SoulShaderStorage;
import net.soul.shade.api.storage.shard.ShardBufferStorage;
import org.joml.Vector3f;

public final class BlastChargeEntityRenderer {

    private static final float SCALE = 0.75f;

    // copy of the grenade one basically
    private static final Shard shard = new Shard();

    static {
        shard.setName("blast_charge_entity")
                .setCull(false)
                .setDepthMask(true)
                .setDepthTest(true)
                .setBlend(true)
                .setBlendMode(SoulBlendMode.DEFAULT);
    }

    private BlastChargeEntityRenderer() {}

    public static void render(Vector3f position, Vector3f rot) {
        if (ShaderCompat.isRenderingShadowPass()) return;
        if (ShaderCompat.isShaderPackInUse() && !ShaderEntityQueue.isFlushing()) {
            ShaderEntityQueue.enqueueBlastCharge(position, rot);
            return;
        }
        renderDirect(position, rot);
    }

    public static void renderDirect(Vector3f position, Vector3f rot) {
        shard.setBuffer(ShardBufferStorage.get("cosmos", "item/blast_charge"));
        shard.setShader(SoulShaderStorage.getShader("cosmos", "light/basic"));
        shard.setModel(ModelMatrices.at(position, rot, SCALE));
        shard.setSamplerMap(new SoulSamplerMap()
                .set("Albedo", new SoulSampler("cosmos:textures/item/blast_charge.png")));

        SoulRenderer.render(shard);
    }
}
