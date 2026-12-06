package net.distant.cosmos.core.client.render.ship;

import net.distant.cosmos.CosmosMod;
import net.distant.cosmos.api.universe.registry.CosmosShape;
import net.distant.cosmos.api.universe.registry.shader.CosmosShader;
import net.distant.cosmos.core.client.render.universe.gl.PolygonOffset;
import net.distant.cosmos.core.registry.CosmosShaders;
import net.minecraft.world.phys.Vec3;
import net.soul.shade.api.shard.Color;
import net.soul.shade.api.shard.Shard;
import net.soul.shade.api.state.SoulBlendMode;
import net.soul.shade.api.storage.shader.core.SoulShaderStorage;
import net.soul.shade.api.uniform.SoulUniformMap;
import org.joml.Matrix4f;
import org.joml.Vector3f;

public class ThrustRenderer {
    public record ThrustColors(Color core, Color plume, Color shock) {
        public ThrustColors withCore(Color core) {
            return new ThrustColors(core, this.plume, this.shock);
        }

        public ThrustColors withPlume(Color plume){
            return new ThrustColors(this.core, plume, this.shock);
        }
        public ThrustColors withShock(Color shock) {
            return new ThrustColors(this.core, this.plume, shock);
        }
    }

    public enum ThrustType {
        ION(
                CosmosShader.THRUST_ION,
                new ThrustColors(
                        new Color(0.1f,0.5f, 1.0f),
                        new Color(0.1f, 0.5f, 1.0f),
                        new Color(0.3f, 0.7f, 1.0f)),
                new Vec3(0.999, 2.49,0.999)),

        FRONTIER(
                CosmosShader.THRUST_FRONTIER,
                new ThrustColors(
                        new Color(1.0f, 0.4f, 0.2f),
                        new Color(0.9f, 0.6f, 0.4f),
                        new Color(1.0f, 0.5f, 0.5f)),
                new Vec3(0.999,2.91, 0.999)),

        RAPTOR(
                CosmosShader.THRUST_RAPTOR,
                new ThrustColors(
                        new Color(0.0f, 0.7f, 0.9f),
                        new Color(0.2f, 0.3f, 0.7f),
                        new Color(0.8f, 1.0f, 1.0f)),
                new Vec3(0.999, 3.91, 0.999)),

        HAWK(
                CosmosShader.THRUST_HAWK,
                new ThrustColors(
                        new Color(0.9f, 0.3f, 0.2f),
                        new Color(1.0f, 0.6f, 0.3f),
                        new Color(1.0f, 0.7f, 0.1f)),
                new Vec3(0.999, 4.90, 0.999));
        private final CosmosShader shader;
        private final ThrustColors defaultColors;
        private final Vec3 defaultScale;

        ThrustType(CosmosShader shader, ThrustColors defaultColors, Vec3 defaultScale) {
            this.shader = shader;
            this.defaultColors = defaultColors;
            this.defaultScale = defaultScale;
        }

        public CosmosShader getShader() {
            return shader;
        }


        public ThrustColors getDefaultColors() {
            return defaultColors;
        }

        public Vec3 getDefaultScale() {
            return defaultScale;
        }
    }

    public record Surface(float fit, float strength, boolean active, Vector3f normal){

        public static final Surface NONE= new Surface(1.0F, 0.0F, false, new Vector3f(0.0F, 1.0F, 0.0F));
    }
    private static final double MAX_BEND=1.3D;
    private static final double STAGNATE = 0.5D;
    private static final float CUSHION_MIN = 0.4F;
    private static final float CUSHION_MAX = 2.0F;
    private static final float OPEN_TOP = 1000.0F;
    private static final float OFFSET_FACTOR = -2.0F;
    private static final float OFFSET_UNITS = -24.0F;
    private static final float RING_REACH = 3.0F;

    private static final Shard thrustShard = glowShard("thrust");
    private static final Shard ringShard = glowShard("thrust_ring");

    private static Shard glowShard(String name) {
        Shard shard = new Shard();
        shard.setName(name)
                .setCull(true)
                .setDepthMask(false)
                .setDepthTest(true)
                .setBlend(true)
                .setBlendMode(SoulBlendMode.ADD_ALPHA);
        return shard;
    }

    public static void renderRing(Vec3 position,Vec3 rotation, float radius, float tube,
                                  Matrix4f viewMat, Matrix4f projMat,
                                  ThrustColors colors, float progress){
        float reach = tube * RING_REACH;
        float span= (radius + reach) * 2.0F;
        Vec3 size=new Vec3(span, reach*2.0F, span);
        CosmosShape.INVERTED_CUBE.bind(ringShard);
        ringShard.setView(viewMat);
        ringShard.setProjection(projMat);
        ringShard.setShader(SoulShaderStorage.getShader(CosmosMod.MODID, CosmosShaders.THRUST_RING));
        ringShard.setModel(position, rotation, size);

        SoulUniformMap uniforms = new SoulUniformMap();
        uniforms.setFloat("Progress", progress);
        uniforms.setFloat("Radius", radius);
        uniforms.setFloat("Tube", tube);
        uniforms.setVec3("RingColor", colors.shock().toVec3());
        uniforms.setVec3("CoreColor", colors.core().toVec3());
        uniforms.setVec3("Size", new Vector3f((float) size.x, (float) size.y, (float) size.z));
        ringShard.setUniformMap(uniforms);
        PolygonOffset.render(ringShard, OFFSET_FACTOR, OFFSET_UNITS);
    }

    public static void render(ThrustType type,
                              Vec3 position,Vec3 rotation, Vec3 scale,
                              Matrix4f viewMat, Matrix4f projMat,
                              float power) {
        render(type, position, rotation, scale, viewMat, projMat, type.getDefaultColors(), power, Vec3.ZERO);
    }

    public static void render(ThrustType type,
                              Vec3 position, Vec3 rotation, Vec3 scale,
                              Matrix4f viewMat, Matrix4f projMat,
                              ThrustColors colors, float power) {
        render(type, position, rotation, scale, viewMat, projMat, colors, power, Vec3.ZERO);
    }

    public static void render(ThrustType type,
                              Vec3 position, Vec3 rotation, Vec3 scale,
                              Matrix4f viewMat, Matrix4f projMat,
                              ThrustColors colors, float power, Vec3 bend) {
        render(type,position, rotation, scale, viewMat,projMat, colors, power, bend, 1.0F, Surface.NONE);
    }

    public static void render(ThrustType type,
                              Vec3 position, Vec3 rotation, Vec3 scale,
                              Matrix4f viewMat, Matrix4f projMat,
                              ThrustColors colors, float power, Vec3 bend,float brightness) {
        render(type, position, rotation, scale, viewMat, projMat, colors, power, bend,brightness, Surface.NONE);
    }

    public static void render(ThrustType type,
                              Vec3 position, Vec3 rotation, Vec3 scale,
                              Matrix4f viewMat, Matrix4f projMat,
                              ThrustColors colors, float power, Vec3 bend, float brightness,
                              Surface surface) {
        Vec3 baseScale= scale == null ? type.getDefaultScale() : scale;
        double bendX = Math.max(-MAX_BEND, Math.min(MAX_BEND, bend.x));
        double bendZ = Math.max(-MAX_BEND, Math.min(MAX_BEND, bend.z));
        double widen = 1.0D+STAGNATE*surface.strength();
        Vec3 shapedScale= new Vec3(
                baseScale.x * widen + 2.0D * Math.abs(bendX),
                baseScale.y * surface.fit(),
                baseScale.z * widen + 2.0D * Math.abs(bendZ)
        );

        CosmosShape.INVERTED_CUBE.bind(thrustShard);
        thrustShard.setView(viewMat);
        thrustShard.setProjection(projMat);
        thrustShard.setShader(SoulShaderStorage.getShader(CosmosMod.MODID, type.getShader().path()));
        thrustShard.setModel(position, rotation, shapedScale);
        thrustShard.setUniformMap(buildUniforms(colors, power, brightness, baseScale, shapedScale, bendX, bendZ, widen, surface));
        PolygonOffset.render(thrustShard, OFFSET_FACTOR, OFFSET_UNITS);
    }

    private static SoulUniformMap buildUniforms(ThrustColors colors, float power, float brightness,
                                                Vec3 baseScale, Vec3 shapedScale, double bendX, double bendZ,
                                                double widen, Surface surface) {
        SoulUniformMap uniforms = new SoulUniformMap();
        uniforms.setFloat("Power", power);
        uniforms.setFloat("Brightness", brightness);
        uniforms.setVec3("CoreColor", colors.core().toVec3());
        uniforms.setVec3("PlumeColor", colors.plume().toVec3());
        uniforms.setVec3("ShockColor", colors.shock().toVec3());
        uniforms.setVec3("Bend", new Vector3f(
                (float) (bendX / shapedScale.x),
                0.0F,
                (float) (bendZ / shapedScale.z)
        ));
        uniforms.setVec3("Shrink", new Vector3f(
                (float) (baseScale.x / shapedScale.x),
                1.0F,
                (float)(baseScale.z / shapedScale.z)
        ));

        boolean active = surface.active();
        float fit=surface.fit();
        Vector3f surfaceNormal=surface.normal();

        uniforms.setFloat("Fit", fit);
        uniforms.setFloat("Top", active ? fit - 0.5F : OPEN_TOP);
        uniforms.setFloat("Widen", (float) widen);
        uniforms.setFloat("Contact", active ? 1.0F : 0.0F);
        uniforms.setFloat("Cushion", Math.max(CUSHION_MIN, Math.min(CUSHION_MAX, 0.5F * fit * (float) baseScale.y)));
        uniforms.setFloat("Stagnate", (float) (STAGNATE*surface.strength()));
        uniforms.setVec3("SurfaceNormal", new Vector3f(
                surfaceNormal.x*(float) shapedScale.x,
                surfaceNormal.y * (float) baseScale.y,
                surfaceNormal.z*(float) shapedScale.z
        ));
        uniforms.setVec3("SurfacePoint", new Vector3f(0.0F, fit-0.5F,0.0F));
        return uniforms;
    }
}
