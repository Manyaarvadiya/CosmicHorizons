package net.distant.cosmos.core.client.render.weather;

import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import net.distant.cosmos.CosmosMod;
import net.distant.cosmos.api.universe.registry.shader.CosmosShader;
import net.distant.cosmos.core.weather.meteor.MeteorType;
import net.minecraft.world.phys.Vec3;
import net.soul.shade.api.buffer.SoulBuffer;
import net.soul.shade.api.render.soul.SoulRenderer;
import net.soul.shade.api.sampler.SoulSampler;
import net.soul.shade.api.sampler.SoulSamplerMap;
import net.soul.shade.api.shard.Shard;
import net.soul.shade.api.state.SoulBlendMode;
import net.soul.shade.api.storage.shader.core.SoulShaderStorage;
import net.soul.shade.api.storage.shard.ShardBufferStorage;
import net.soul.shade.api.uniform.SoulUniformMap;
import net.soul.shade.impl.client.render.bloom.SoulBloomRenderer;
import org.joml.Matrix4f;
import org.joml.Vector3f;

public class MeteorRenderer {

    private static final Shard flameShard = new Shard();

    static {
        flameShard.setName("meteor_effect")
                .setCull(true)
                .setDepthMask(false)
                .setDepthTest(true)
                .setBlend(true)
                .setBlendMode(SoulBlendMode.ADD);
    }

    public static void render(Vec3 worldPosition, Vec3 modelRotation, Vec3 scale,
                              Matrix4f viewMatrix, Matrix4f projectionMatrix,
                              SoulBuffer shardBuffer,SoulSampler sampler,
                              float flightSpeed, Vector3f travelDirection) {

        boolean tailsEnabled = WeatherSettings.meteorTails();
        boolean hasMotion = tailsEnabled && flightSpeed > 0f && travelDirection != null && travelDirection.lengthSquared() > 0f;

        // system.out.println("meteor vel " + vel + " tails " + tailsEnabled);
        flameShard.setBuffer(shardBuffer);
        flameShard.setModel(worldPosition, Vec3.ZERO, scale);
        flameShard.setView(viewMatrix);
        flameShard.setProjection(projectionMatrix);
        SoulUniformMap motionUniforms = new SoulUniformMap();
        motionUniforms.setFloat("Velocity", flightSpeed);
        motionUniforms.setVec3("Direction", travelDirection != null ? travelDirection : new Vector3f(0f));
        if (hasMotion) {
            flameShard.setShader(SoulShaderStorage.getShader(CosmosMod.MODID, CosmosShader.REENTRY_FLAME.path()));
            flameShard.setCull(false);
            flameShard.setDepthMask(false);
            flameShard.setPostState(() -> RenderSystem.blendFuncSeparate(
                    GlStateManager.SourceFactor.SRC_ALPHA,
                    GlStateManager.DestFactor.ONE_MINUS_SRC_ALPHA,
                    GlStateManager.SourceFactor.ONE,
                    GlStateManager.DestFactor.ZERO));
            flameShard.setUniformMap(motionUniforms);
            SoulRenderer.render(flameShard);
        }

        flameShard.setModel(worldPosition, modelRotation, scale);
        flameShard.setUniformMap(motionUniforms);
        flameShard.setSamplerMap(new SoulSamplerMap().set("Albedo", sampler));
        flameShard.setShader(SoulShaderStorage.getShader(CosmosMod.MODID, CosmosShader.REENTRY_SHOCK.path()));
        flameShard.setBlendMode(SoulBlendMode.DEFAULT);
        flameShard.setCull(true);
        flameShard.setDepthMask(true);

        SoulBloomRenderer.bind();
        SoulRenderer.render(flameShard);
    }

    public static void render(MeteorType type,
                              Vec3 worldPosition, Vec3 modelRotation,Vec3 scale,
                              Matrix4f viewMatrix, Matrix4f projectionMatrix,
                              float flightSpeed, Vector3f travelDirection){
        render(worldPosition, modelRotation, scale, viewMatrix, projectionMatrix,
                ShardBufferStorage.get(CosmosMod.MODID, type.bufferKey),
                new SoulSampler(type.texturePath),
                flightSpeed, travelDirection);
    }
}
