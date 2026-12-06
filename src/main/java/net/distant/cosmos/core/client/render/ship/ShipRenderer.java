package net.distant.cosmos.core.client.render.ship;

import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import net.distant.cosmos.CosmosMod;
import net.distant.cosmos.api.ship.client.ShipLook;
import net.distant.cosmos.api.ship.client.ShipLooks;
import net.distant.cosmos.api.universe.registry.shader.CosmosShader;
import net.distant.cosmos.core.client.render.universe.math.CameraSpace;
import net.distant.cosmos.core.entity.ship.Spaceship;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import net.soul.shade.api.storage.shard.ShardBufferStorage;
import net.soul.shade.api.render.soul.SoulRenderer;
import net.soul.shade.api.sampler.SoulSampler;
import net.soul.shade.api.sampler.SoulSamplerMap;
import net.soul.shade.api.shard.Color;
import net.soul.shade.api.shard.Shard;
import net.soul.shade.api.state.SoulBlendMode;
import net.soul.shade.api.storage.shader.core.SoulShaderStorage;
import net.soul.shade.api.uniform.SoulUniformArray;
import net.soul.shade.api.uniform.SoulUniformMap;
import net.soul.shade.api.uniform.SoulUniformType;
import net.soul.shade.impl.client.render.bloom.SoulBloomRenderer;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.List;
public class ShipRenderer {

    public static final float DIVS = 16f;

    private static final float MIN_VISIBLE_POWER = 0.01f;
    private static final double PROBE_RADIUS = 0.42D;
    private static final float GIMBAL_LIMIT = 0.999999f;
    private static final float LINEAR_BEND = 0.45f;
    private static final float SPIN_BEND = 15.0f;
    private static final float FORWARD_FADE = 0.2f;
    private static final float SUPER_POWER = 0.3f;
    private static final float RING_DIAMETER = 18.0f;
    private static final float RING_TRAVEL = 8.0f;
    private static final float RING_START = 0.6f;
    private static final float RING_EDGE = 0.94f;
    private static final float RING_EASE = 2.5f;
    private static final float TUBE_MIN = 0.07f;
    private static final float TUBE_MAX = 0.2f;
    private static final float DRIFT_MIN=0.03f;
    private static final float DRIFT_SPAN = 0.92f;
    private static final float WAVE_LIFE = 34.0f;
    private static final float WAVE_DELAY = 12.0f;
    private static final CosmosShader[] ENVELOPE_PASSES = {CosmosShader.REENTRY_SHIP_ENVELOPE};
    public static final class ThrustData {
        public final Vec3 localPosition;
        public final Vec3 scale;
        public final ThrustRenderer.ThrustType type;
        public final ThrustRenderer.ThrustColors colors;
        public final boolean reverse;
        public float power;
        final Matrix3f localBasis;
        final float halfLength;
        final Vector3f localPos;

        public ThrustData(Vec3 localPosition, Vec3 localRot, Vec3 scale,
                          ThrustRenderer.ThrustType type,
                          ThrustRenderer.ThrustColors colors,
                          float power) {
            this(localPosition, localRot, scale, type, colors, power, false);
        }

        public ThrustData(Vec3 localPosition, Vec3 localRot,Vec3 scale,
                          ThrustRenderer.ThrustType type,
                          ThrustRenderer.ThrustColors colors,
                          float power, boolean reverse) {
            this.localPosition = localPosition;
            this.scale = scale;
            this.type= type;
            this.colors = colors;
            this.reverse=reverse;
            this.power = power;

            this.localBasis = basisOf(localRot);
            this.halfLength = (float) scale.y / 2f + 0.001f;
            this.localPos = new Vector3f((float)localPosition.x, (float) localPosition.y, (float)localPosition.z);
        }

        public ThrustData(Vec3 localPosition, Vec3 localRot, Vec3 scale,
                          ThrustRenderer.ThrustType type, float power){
            this(localPosition, localRot, scale, type, null, power);
        }
        public ThrustData(Vec3 localPosition, Vec3 localRot, Vec3 scale,
                          ThrustRenderer.ThrustType type, float power, boolean reverse){
            this(localPosition, localRot, scale, type, null, power, reverse);
        }

        public ThrustData withPower(float power){
            this.power = power;
            return this;
        }
    }

    private static final Shard ship = new Shard();
    private static final Shard flame = new Shard();
    private static final Matrix3f nozBas = new Matrix3f();
    private static final Vector3f nozPos = new Vector3f();
    private static final Vector3f exhVel = new Vector3f();
    private static final Vector3f plumeVel = new Vector3f();
    private static final Matrix3f podTmp = new Matrix3f();

    static {
        ship.setName("ship")
                .setCull(false)
                .setDepthMask(true)
                .setDepthTest(true)
                .setBlend(true)
                .setBlendMode(SoulBlendMode.DEFAULT);

        // firefly strips are seen from both sides so no culling. no depth write so the passes dont block each other
        flame.setName("ship_reentry_envelope")
                .setCull(false)
                .setDepthMask(false)
                .setDepthTest(true)
                .setBlend(true)
                .setBlendMode(SoulBlendMode.ADD);
        flame.setPostState(() -> RenderSystem.blendFuncSeparate(
                GlStateManager.SourceFactor.SRC_ALPHA,
                GlStateManager.DestFactor.ONE_MINUS_SRC_ALPHA,
                GlStateManager.SourceFactor.ONE,
                GlStateManager.DestFactor.ZERO));
    }

    public static void render(Vec3 position, Vec3 rotation, float scale,
                              Matrix4f viewMat, Matrix4f projMat,
                              Vector3f lightPosition) {
        render(position, rotation, scale, viewMat, projMat, List.of(), -1f, lightPosition);
    }
    public static void render(Vec3 position, Vec3 rotation, float scale,
                              Matrix4f viewMat, Matrix4f projMat,
                              List<ThrustData> thrusters,
                              Vector3f lightPosition) {
        render(position, rotation, scale, viewMat, projMat, thrusters, -1f, lightPosition);
    }

    public static void render(Vec3 position, Vec3 rotation, float scale,
                              Matrix4f viewMat,Matrix4f projMat,
                              List<ThrustData> thrusters, float globalPower,
                              Vector3f lightPosition) {
        draw(position, rotation, basisOf(rotation), scale, viewMat, projMat,
                thrusters, globalPower, 0.0f, 0.0f, ShipAnimation.rest(), ShipEffects.NONE, ShipReentry.NONE, Vec3.ZERO, new Vector3f(), null, lightPosition, ShipLook.standard());
    }

    public static void render(Spaceship spaceship, float partialTick, Vec3 position, float scale,
                              Matrix4f viewMat, Matrix4f projMat,
                              List<ThrustData> thrusters,
                              Vector3f lightPosition) {
        Matrix3f basis = new Matrix3f().set(spaceship.getRotations(partialTick));

        Vec3 velocity = new Vec3(
                spaceship.getX() - spaceship.xo,
                spaceship.getY() - spaceship.yo,
                spaceship.getZ() - spaceship.zo
        );

        Vector3f spin = spinOf(spaceship, basis);

        List<Matrix4f> bones = ShipAnimation.pose(spaceship, partialTick);
        ShipEffects.Frame effects = ShipEffects.frame(spaceship, partialTick);
        ShipReentry.Frame heat = ShipReentry.frame(spaceship, partialTick);

        draw(position, eulerOf(basis), basis, scale, viewMat, projMat,
                thrusters, effects.throttle(), ShipAnimation.level(spaceship), ShipAnimation.landing(spaceship), bones, effects, heat, velocity, spin,spaceship, lightPosition, ShipLooks.of(spaceship));
    }

    private static Vector3f spinOf(Spaceship spaceship, Matrix3f basis) {
        Quaternionf delta = new Quaternionf(spaceship.getRotationsO())
                .conjugate()
                .mul(spaceship.getRotations());
        // flip so w stays positive, shortest turn
        if (delta.w < 0.0f) {
            delta.x = -delta.x;
            delta.y= -delta.y;
            delta.z = -delta.z;
        }

        return basis.transform(new Vector3f(delta.x, delta.y, delta.z).mul(2.0f));
    }
    private static void draw(Vec3 position, Vec3 rotation, Matrix3f shipBasis, float scale,
                             Matrix4f viewMat, Matrix4f projMat,
                             List<ThrustData> thrusters, float globalPower, float reverseLevel, float landingLevel, List<Matrix4f> bones,
                             ShipEffects.Frame effects, ShipReentry.Frame heat, Vec3 velocity, Vector3f spin, Entity probe, Vector3f lightPosition, ShipLook look) {
        CameraSpace camSpace = CameraSpace.of(viewMat);
        Vec3 anchor = camSpace.position(position);
        boolean burning = heat.heat() > ShipReentry.VISIBLE;

        setupShard(anchor, rotation,scale, camSpace.view(), projMat, camSpace.point(lightPosition),
                bones, heat.look(), look);
        SoulRenderer.render(ship);
        SoulBloomRenderer.bind();

        // after the hull, before the thrusters
        if(burning) {
            renderEnvelope(anchor, rotation, scale, shipBasis, camSpace.view(), projMat, heat, bones, look);
        }

        if (thrusters == null || thrusters.isEmpty()) {
            return;
        }

        float unitScale = scale / DIVS;
        float glow = effects.glow();
        Matrix4f pod = landingLevel > 0.0f ? ShipAnimation.pod(bones, look) : null;
        Vector3f worldVelocity = new Vector3f((float) velocity.x, (float) velocity.y, (float) velocity.z);
        for(int shipModelPartIndex = 0; shipModelPartIndex < thrusters.size(); shipModelPartIndex++){
            ThrustData thruster = thrusters.get(shipModelPartIndex);
            nozPos.set(thruster.localPos);

            boolean podMounted = !thruster.reverse && pod != null;

            if(podMounted) {
                nozPos.div(DIVS);
                pod.transformPosition(nozPos);
                nozPos.mul(DIVS);
            }

            nozPos.mul(unitScale);
            shipBasis.transform(nozPos);

            if (podMounted){
                podTmp.set(pod);
                shipBasis.mul(podTmp, nozBas).mul(thruster.localBasis);
            }else {
                shipBasis.mul(thruster.localBasis, nozBas);
            }

            ThrustRenderer.ThrustColors colors = thruster.colors != null ? thruster.colors : thruster.type.getDefaultColors();


            float effectivePower = powerOf(thruster, globalPower, reverseLevel, effects);
            // system.err.println("power?? " + effectivePower);

            if(effectivePower <= MIN_VISIBLE_POWER) {
                continue;
            }

            Vec3 plumeScale = thruster.reverse ? thruster.scale : new Vec3(thruster.scale.x * effects.width(), thruster.scale.y * effects.length(), thruster.scale.z * effects.width());

            ThrustRenderer.Surface surface = ThrustRenderer.Surface.NONE;

            if(probe != null){
                ThrustContact contact = ThrustContact.of(probe.getUUID(), shipModelPartIndex);
                Vec3 nozzle = new Vec3(position.x + nozPos.x, position.y + nozPos.y, position.z + nozPos.z);
                Vec3 exhaust = new Vec3(-nozBas.m10(), -nozBas.m11(), -nozBas.m12());
                Vec3 sideX = new Vec3(nozBas.m00(), nozBas.m01(), nozBas.m02());
                Vec3 sideZ = new Vec3(nozBas.m20(), nozBas.m21(), nozBas.m22());
                double radius = Math.max(plumeScale.x, plumeScale.z) * PROBE_RADIUS;
                contact.update(probe, nozzle, exhaust, sideX, sideZ, plumeScale.y, radius, effectivePower);
                if (contact.active() || contact.strength() > 0.0f){
                    Vector3f normal = nozBas.transformTranspose(contact.normal(), new Vector3f());
                    normal.y = -normal.y;
                    surface=new ThrustRenderer.Surface(contact.fit(), contact.strength(), contact.active(), normal);
                }
            }

            float halfLength = (float) plumeScale.y * surface.fit() / 2f + 0.001f;

            float plumeOffsetX = nozPos.x - nozBas.m10() * halfLength;
            float plumeOffY = nozPos.y - nozBas.m11() * halfLength;
            float plumeOffZ = nozPos.z - nozBas.m12()*halfLength;

            spin.cross(nozPos, plumeVel).mul(SPIN_BEND);
            plumeVel.add(worldVelocity.x * LINEAR_BEND, worldVelocity.y * LINEAR_BEND, worldVelocity.z*LINEAR_BEND);
            nozBas.transformTranspose(plumeVel, exhVel);

            ThrustRenderer.render(
                    thruster.type,
                    new Vec3(anchor.x + plumeOffsetX, anchor.y + plumeOffY, anchor.z + plumeOffZ),
                    eulerOf(nozBas),
                    plumeScale,
                    camSpace.view(), projMat,
                    colors,
                    effectivePower,
                    new Vec3(-exhVel.x, 0.0, -exhVel.z),
                    thruster.reverse ? 1.0f : glow,
                    surface);
        }

        renderBooms(thrusters, shipBasis, unitScale,anchor, camSpace.view(), projMat, effects.burstAge(), effects.waves());
    }

    private static void renderEnvelope(Vec3 anchor, Vec3 rotation, float scale, Matrix3f shipBasis,
                                       Matrix4f viewMat, Matrix4f projMat, ShipReentry.Frame heat, List<Matrix4f> bones, ShipLook look) {
        // the shader works on the skinned verts (model space), so the world travel dir goes back through the ship rotation (transpose = inverse here)
        Vector3f localDir = shipBasis.transformTranspose(new Vector3f(heat.direction()), new Vector3f());

        flame.setBuffer(ShardBufferStorage.get(look.shardNamespace(), look.shardPath()));
        flame.setModel(anchor, rotation, new Vec3(scale, scale, scale));
        flame.setProjection(projMat);
        flame.setView(viewMat);

        for (CosmosShader activeShaderPass : ENVELOPE_PASSES) {
            SoulUniformMap uniforms = new SoulUniformMap();
            uniforms.setVec3("Direction", localDir);
            uniforms.setFloat("Heat", heat.heat());
            uniforms.setFloat("Clock", heat.clock());
            uniforms.setMat4Array("BoneTransforms", new SoulUniformArray(SoulUniformType.MAT4, bones));

            flame.setShader(SoulShaderStorage.getShader(CosmosMod.MODID, activeShaderPass.path()));
            flame.setUniformMap(uniforms);
            SoulRenderer.render(flame);
        }
    }

    private static void renderBooms(List<ThrustData> thrusters, Matrix3f shipBasis, float unitScale, Vec3 anchor,
                                    Matrix4f viewMat, Matrix4f projMat, float burstAge, int waves){
        if (burstAge >= WAVE_DELAY * (waves - 1) + WAVE_LIFE) return;

        ThrustData lead = null;
        int count = 0;
        nozPos.zero();

        for (ThrustData thruster : thrusters) {
            if (thruster.reverse){
                continue;
            }

            if (lead == null) {
                lead = thruster;
            }

            nozPos.add(thruster.localPos);
            count++;
        }


        if (lead == null){
            return;
        }

        nozPos.mul(unitScale / count);
        shipBasis.transform(nozPos);
        shipBasis.mul(lead.localBasis, nozBas);
        Vec3 nozzle = new Vec3(anchor.x + nozPos.x, anchor.y + nozPos.y, anchor.z + nozPos.z);
        Vec3 rotation = eulerOf(nozBas);
        ThrustRenderer.ThrustColors colors =lead.colors != null ? lead.colors : lead.type.getDefaultColors();

        for(int i = 0; i < waves; i++) {
            float age = burstAge - i*WAVE_DELAY;
            if(age < 0.0f || age >= WAVE_LIFE) continue;

            float progress = age / WAVE_LIFE;
            float easedProgress = 1.0f - (float) Math.pow(1.0f - progress, RING_EASE);
            float radius = Mth.lerp(easedProgress, RING_START, RING_DIAMETER * 0.5f * RING_EDGE);
            float tube = Mth.lerp(easedProgress, TUBE_MIN, TUBE_MAX);
            float drift = RING_TRAVEL * (DRIFT_MIN + DRIFT_SPAN * easedProgress);

            Vec3 centre = new Vec3(
                    nozzle.x - nozBas.m10() * drift,
                    nozzle.y - nozBas.m11() * drift,
                    nozzle.z-nozBas.m12()*drift);

            ThrustRenderer.renderRing(centre, rotation, radius, tube, viewMat, projMat, colors, progress);
        }
    }

    private static float powerOf(ThrustData thruster, float globalPower, float reverseLevel, ShipEffects.Frame effects) {
        if(thruster.reverse) return FadeBetween.smooth(0.0f, 1.0f, effects.reverse())*effects.brake();

        float basePower = globalPower >= 0f ? globalPower : thruster.power;
        return basePower * (1.0f - FadeBetween.smooth(0.0f, FORWARD_FADE, reverseLevel)) * (1.0f + SUPER_POWER * effects.superLevel());
    }

    private static Matrix3f basisOf(Vec3 rotation) {
        return new Matrix3f()
                .rotateY((float) Math.toRadians(-rotation.y))
                .rotateX((float) Math.toRadians(rotation.x))
                .rotateZ((float) Math.toRadians(-rotation.z));
    }


    private static Vec3 eulerOf(Matrix3f basis){
        float sinX = Math.max(-1f, Math.min(1f, -basis.m21()));
        float pitch = (float)Math.toDegrees(Math.asin(sinX));
        float yaw;
        float roll;

        // roll is dropped near gimbal lock
        if (Math.abs(sinX) < GIMBAL_LIMIT) {
            yaw = (float) -Math.toDegrees(Math.atan2(basis.m20(), basis.m22()));
            roll = (float) -Math.toDegrees(Math.atan2(basis.m01(), basis.m11()));
        } else {
            yaw = (float) -Math.toDegrees(Math.atan2(-basis.m02(), basis.m00()));
            roll = 0f;
        }

        return new Vec3(pitch, yaw, roll);
    }

    private static void setupShard(Vec3 position, Vec3 rotation, float scale,
                                   Matrix4f viewMat, Matrix4f projMat,
                                   Vector3f lightPosition, List<Matrix4f> bones, float planetLook, ShipLook look) {


        ship.setBuffer(ShardBufferStorage.get(look.shardNamespace(), look.shardPath()));
        ship.setShader(SoulShaderStorage.getShader(look.shaderNamespace(), look.shaderPath()));
        ship.setModel(position, rotation, new Vec3(scale, scale, scale));
        ship.setProjection(projMat);
        ship.setView(viewMat);

        SoulUniformMap uniforms = new SoulUniformMap();
        uniforms.setVec3("LightPosition", lightPosition);
        uniforms.setVec3("LightColor", Color.WHITE.toVec3());
        uniforms.setFloat("PlanetLook", planetLook);
        uniforms.setMat4Array("BoneTransforms", new SoulUniformArray(SoulUniformType.MAT4, bones));
        SoulSamplerMap samplers = new SoulSamplerMap();
        samplers.set("Albedo", new SoulSampler(look.albedoTexture()));
        samplers.set("Normal", new SoulSampler(look.normalTexture()));
        samplers.set("Emissive", new SoulSampler(look.emissiveTexture()));

        ship.setUniformMap(uniforms);
        ship.setSamplerMap(samplers);
    }
}
