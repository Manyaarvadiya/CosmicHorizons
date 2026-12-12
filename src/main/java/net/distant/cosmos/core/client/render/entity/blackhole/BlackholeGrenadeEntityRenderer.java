package net.distant.cosmos.core.client.render.entity.blackhole;

import net.distant.cosmos.core.client.render.universe.compat.ShaderCompat;
import net.distant.cosmos.core.client.render.universe.compat.ShaderEntityQueue;
import net.distant.cosmos.core.client.render.universe.math.ModelMatrices;
import net.distant.cosmos.core.physics.BallPhysics;
import net.distant.cosmos.core.physics.Easing;
import net.distant.cosmos.core.physics.grenade.GrenadePhase;
import net.distant.cosmos.core.physics.grenade.GrenadeSettings;
import net.minecraft.util.Mth;
import net.soul.shade.api.render.soul.SoulRenderer;
import net.soul.shade.api.sampler.SoulSampler;
import net.soul.shade.api.sampler.SoulSamplerMap;
import net.soul.shade.api.shard.Shard;
import net.soul.shade.api.state.SoulBlendMode;
import net.soul.shade.api.storage.shader.core.SoulShaderStorage;
import net.soul.shade.api.storage.shard.ShardBufferStorage;
import org.joml.Vector3f;

import java.util.HashMap;
import java.util.Map;

public final class BlackholeGrenadeEntityRenderer {

    private static final float MESH_SCALE = 0.75f;
    private static final float PEAK_SCALE = 1.12f;

    // shard = one draw call description (buffer + shader + model matrix + samplers) for the soul renderer
    private static final Shard shard = new Shard();
    private static final Map<Integer, GrenadePhase> lastPhases = new HashMap<>();
    private static final Map<Integer, Float> lastBlackholeScales = new HashMap<>();

    static {
        shard.setName("blackhole_grenade_entity")
                .setCull(false)
                .setDepthMask(true)
                .setDepthTest(true)
                .setBlend(true)
                .setBlendMode(SoulBlendMode.DEFAULT);
    }

    private BlackholeGrenadeEntityRenderer() {}

    // in the blackhole phase the ball is replaced by the warp
    public static void render(int entityId, Vector3f position, Vector3f rot, BallPhysics physics, float partialTick) {
        if(ShaderCompat.isRenderingShadowPass()) return;
        if (ShaderCompat.isShaderPackInUse() && !ShaderEntityQueue.isFlushing()){
            ShaderEntityQueue.enqueueBlackholeGrenade(entityId, position, rot, physics, partialTick);
            return;
        }
        renderDirect(entityId, position, rot, physics, partialTick);
    }

    public static void renderDirect(int entityId, Vector3f position, Vector3f rot, BallPhysics physics, float partialTick) {
        GrenadePhase phase = trackPhase(entityId, physics);

        if(phase == GrenadePhase.BLACKHOLE) {
            float holeScale=blackholeScale(entityId, physics, partialTick);
            BlackholeWarpRenderer.render(position, rot, MESH_SCALE * holeScale);
            return;
        }

        float meshScale = MESH_SCALE * collapseScale(phase, physics, partialTick);
        if(meshScale <= 0f) return;

        // everything but the model matrix and textures could be set once
        shard.setBuffer(ShardBufferStorage.get("cosmos", "item/blackhole_grenade"));
        shard.setShader(SoulShaderStorage.getShader("cosmos", "light/basic"));
        shard.setModel(ModelMatrices.at(position, rot, meshScale));
        shard.setSamplerMap(new SoulSamplerMap()
                .set("Albedo", new SoulSampler("cosmos:textures/item/blackhole_grenade.png")));

        SoulRenderer.render(shard);
    }

    private static GrenadePhase trackPhase(int entityId, BallPhysics physics) {
        if (physics == null) {
            return lastPhases.getOrDefault(entityId, GrenadePhase.NONE);
        }

        lastPhases.put(entityId,physics.grenadePhase);
        if(physics.grenadePhase == GrenadePhase.BLACKHOLE){
            lastBlackholeScales.put(entityId, physics.blackholeScale);
        }
        return physics.grenadePhase;
    }

    private static float blackholeScale(int entityId, BallPhysics physics, float partialTick) {
        if (physics == null) return lastBlackholeScales.getOrDefault(entityId, 0f);

        return Mth.lerp(Mth.clamp(partialTick, 0f, 1f), physics.prevBlackholeScale, physics.blackholeScale);
    }

    // expand to the peak, spin at the peak, shrink to nothing. both ramps use the PanoramaEngine.smoother step easing
    private static float collapseScale(GrenadePhase phase, BallPhysics physics, float partialTick) {
        if (physics == null) return 1f;

        return switch(phase) {
            case EXPANDING -> {
                float phaseTicksClamped  = Mth.clamp(physics.phaseTicks + partialTick, 0f, GrenadeSettings.EXPAND_TICKS);
                float easedT = Easing.smootherrrstep(phaseTicksClamped / GrenadeSettings.EXPAND_TICKS);
                yield 1f + easedT * (PEAK_SCALE - 1f);
            }
            case SPINNING -> PEAK_SCALE;
            case SHRINKING -> {
                float phaseTicksClamped = Mth.clamp(physics.phaseTicks + partialTick, 0f, GrenadeSettings.SHRINK_TICKS);
                float easedT = Easing.smootherrrstep(phaseTicksClamped / GrenadeSettings.SHRINK_TICKS);
                yield PEAK_SCALE * (1f - easedT);
            }
            default -> 1f;
        };
    }
}