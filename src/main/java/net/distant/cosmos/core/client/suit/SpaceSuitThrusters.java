package net.distant.cosmos.core.client.suit;

import net.distant.cosmos.CosmosMod;
import net.distant.cosmos.core.registry.CosmosParticles;
import net.distant.cosmos.core.suit.SpaceSuitGeometry;
import net.distant.cosmos.core.suit.SpaceSuitMovement;
import net.distant.cosmos.core.capability.suit.SpaceSuitMovementCapability;
import net.distant.cosmos.core.capability.suit.SpaceSuitMovementProvider;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import java.util.List;

@Mod.EventBusSubscriber(modid = CosmosMod.MODID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = {Dist.CLIENT})
public class SpaceSuitThrusters {
    // nozzle = posistion + direction on the suit model. lift / reach are +-1 weights for how much it reacts to up and forward push (that picked top vs bottom nozzles right)
    private record Nozzle(Vector3f position, Vector3f normal, float lift, float reach) {}

    // model coords are in 1/16 block pixels, scale + floor offset converts them to entity space
    private static final float MODEL_SCALE = 1.0F / 16.0F;
    private static final float MODEL_FLOOR = 1.501F;

    private static final float MUZZLE_OFFSET = 0.4F;
    private static final Vector3f CENTER = new Vector3f(0.0F, 6.0F, 0.0F);
    private static final float BACK = 8.0F;
    private static final float SIDE = 6.25F;
    private static final float CORNER_X = 3.5F;
    private static final float TOP = 1.5F;
    private static final float BOTTOM = 9.5F;
    private static final float SIDE_DEPTH = 5.25F;

    // 8 nozzles: 4 on the back, 2 on each side. positions measured off the model file
    private static final List<Nozzle> NOZZLES = List.of(
            nozzle(-CORNER_X, TOP, BACK, 0.0F, 0.0F, 1.0F, 1.0F, 0.0F),
            nozzle(CORNER_X, TOP, BACK, 0.0F, 0.0F, 1.0F, 1.0F, 0.0F),
            nozzle(-CORNER_X, BOTTOM, BACK, 0.0F, 0.0F, 1.0F, -1.0F, 0.0F),
            nozzle(CORNER_X, BOTTOM, BACK, 0.0F, 0.0F, 1.0F, -1.0F, 0.0F),
            nozzle(-SIDE, TOP, SIDE_DEPTH, -1.0F, 0.0F, 0.0F, 1.0F, 1.0F),
            nozzle(-SIDE, BOTTOM, SIDE_DEPTH, -1.0F, 0.0F, 0.0F, -1.0F, 1.0F),
            nozzle(SIDE, TOP, SIDE_DEPTH, 1.0F, 0.0F, 0.0F, 1.0F, 1.0F),
            nozzle(SIDE, BOTTOM, SIDE_DEPTH, 1.0F, 0.0F, 0.0F, -1.0F, 1.0F));
    private static final float BOOST_GAIN = 1.3F;

    private static final float BRAKE_GAIN = 5.0F;

    private static final float STABILIZE_GAIN=7.0F;

    private static final float BRAKE_MIN_SPEED = 0.02F;

    private static final float IDLE_PUSH = 0.05F;

    private static final float PUSH_MIN = 0.15F;

    private static final float SPIN_ACCEL = 4.0F;
    private static final float SPIN_DRIVE = 0.4F;
    private static final float SPIN_MIN = 0.012F;
    private static final float SPIN_FULL = 0.12F;

    private static final float ALIGN_MIN = 0.25F;

    private static final float TURN_MIN = 0.3F;

    private static final float EXHAUST_SPEED = 0.14F;
    private static final float EXHAUST_BOOST = 0.04F;

    private static final float SPEED_VARIANCE = 0.1F;
    private static final float SPRAY = 0.012F;
    private static final float JITTER = 0.002F;
    private static final float VELOCITY_INHERIT = 0.5F;

    private static final float FRONT_FADE = 0.35F;

    private static final double EMIT_RANGE_SQR = 40.0D * 40.0D;

    private static final int MIN_PUFFS = 4;

    private static final int EXTRA_PUFFS = 4;

    @SubscribeEvent
    // thruster particles are visual only, nothing here moves the player
    // runs for every player not just you
    public static void tick(TickEvent.PlayerTickEvent event) {
        if(event.phase != TickEvent.Phase.END || !event.side.isClient()) return;

        Player player = event.player;
        player.getCapability(SpaceSuitMovementProvider.CAPABILITY).ifPresent(suitMovement -> {
            if (!SpaceSuitMovement.isActive(player)){
                suitMovement.resetThrust();
                return;
            }
            Vector3f spin = getSpin(suitMovement.takeThrustDelta(getFrame(player, suitMovement, 1.0F)));
            // demand = how fast the suit wants to spin now (change since last tick * accel + the spin itself * drive)
            Vector3f demand = suitMovement.takeSpinDelta(spin).mul(SPIN_ACCEL).fma(SPIN_DRIVE, spin);

            Vector3f velocity = new Vector3f(
                    (float) (player.getX() - player.xo),
                    (float) (player.getY() - player.yo),
                    (float) (player.getZ() - player.zo));
            Vector3f push = getPush(suitMovement, velocity);
            float strength = Math.min(push.length(), 1.0F);
            float spinRate = demand.length();
            boolean pushing = strength > PUSH_MIN;
            boolean turning = spinRate > SPIN_MIN;

            if(!pushing && !turning) return;
            Minecraft minecraft = Minecraft.getInstance();

            // other players only emit within 40 blocks (EMIT_RANGE_SQR is squared, so no sqrt)
            if(player != minecraft.player
                    && minecraft.gameRenderer.getMainCamera().getPosition().distanceToSqr(player.position()) > EMIT_RANGE_SQR) {
                return;
            }
            emit(player, suitMovement, push, strength, demand, spinRate, velocity, pushing, turning);
        });
    }
    // go through every nozzle and fire it if it lines up with the push or the spin. one particle burst per nozzle per tick
    private static void emit(Player player, SpaceSuitMovementCapability suitMovement, Vector3f push, float strength,
                             Vector3f spin, float spinRate, Vector3f velocity, boolean pushing, boolean turning){
        Quaternionf frame = getFrame(player, suitMovement, 0.0F);

        Vector3f origin = getOrigin(player, suitMovement);
        Vector3f exhaust = pushing ? push.negate(new Vector3f()).normalize() : new Vector3f();
        Vector3f spinAxis = turning ? spin.div(spinRate, new Vector3f()) : new Vector3f();
        float spinPower = Mth.clamp(spinRate / SPIN_FULL, 0.0F, 1.0F);
        Vector3f upVector = new Vector3f(0.0F, 1.0F, 0.0F).rotate(frame);
        Vector3f front = new Vector3f(0.0F, 0.0F, -1.0F).rotate(frame);

        Vector3f center = toLocal(CENTER);
        RandomSource random = player.getRandom();

        // when you crawl in first person the nozzles are in front of the camera, so fade the ones ahead of the eye
        boolean crawlView = suitMovement.isSwimming() && player == Minecraft.getInstance().player
                && Minecraft.getInstance().options.getCameraType().isFirstPerson();
        Vec3 pivot = SpaceSuitGeometry.getBodyPivot(player, 0.0F);
        Vector3f eye = new Vector3f((float) (player.xo + pivot.x), (float) (player.yo + pivot.y), (float) (player.zo + pivot.z));

        Vector3f look  = new Vector3f(0.0F, 0.0F, -1.0F).rotate(SpaceSuitGeometry.getViewRotation(player, 0.0F));
        for (Nozzle nozzle : NOZZLES) {
            Vector3f nozzleLocal = toLocal(nozzle.position());
            Vector3f normal = new Vector3f(-nozzle.normal().x, -nozzle.normal().y, nozzle.normal().z).rotate(frame);
            float linearPush=0.0F;
            if (pushing) {
                // nozzle fires when its normal points along the exhaust direction (or lift / reach lines up)
                float align = Math.max(normal.dot(exhaust),
                        Math.max(exhaust.dot(upVector) * nozzle.lift(), exhaust.dot(front)*nozzle.reach()));
                linearPush = align > ALIGN_MIN ? strength * align : 0.0F;
            }
            float spinPush = 0.0F;

            if (turning){
                // torque = arm x nozzle direction, projected on the spin axis. if it helps the turn, fire
                Vector3f arm = nozzleLocal.sub(center, new Vector3f()).rotate(frame);
                float lever = arm.length();
                Vector3f torque = arm.cross(normal.negate(new Vector3f()), new Vector3f());

                float turnFactor = lever > 1.0E-4F ? torque.dot(spinAxis) / lever : 0.0F;
                spinPush = turnFactor > TURN_MIN ? spinPower * turnFactor : 0.0F;
            }
            float intensity = Mth.clamp(linearPush + spinPush, 0.0F, 1.0F);
            if(intensity <= 0.0F) continue;

            Vector3f direction = new Vector3f(exhaust).mul(linearPush * 0.92F).fma(linearPush * 0.08F + spinPush, normal);
            if(direction.lengthSquared() < 1.0E-6F) continue;
            direction.normalize();
            Vector3f position = nozzleLocal.rotate(frame, new Vector3f()).add(origin).fma(MUZZLE_OFFSET * MODEL_SCALE, normal);

            if(crawlView) {
                float ahead = position.sub(eye, new Vector3f()).dot(look);
                intensity *= Mth.clamp(1.0F - ahead / FRONT_FADE, 0.0F, 1.0F);

                if(intensity <= 0.0F) continue;
            }
            // more intensity = more puffs. spread out along the reach so its a trail not a blob
            int puffs = MIN_PUFFS + (int) (intensity * EXTRA_PUFFS + random.nextFloat());
            float reach = EXHAUST_SPEED + EXHAUST_BOOST * intensity;
            for (int i = 0; i < puffs; i++) {
                Vector3f spray = new Vector3f(direction).add(
                        (float) random.nextGaussian() * SPRAY,
                        (float) random.nextGaussian() * SPRAY,
                        (float) random.nextGaussian() * SPRAY).normalize();
                float puffSpeed = reach * (1.0F - SPEED_VARIANCE * random.nextFloat());

                float puffOffset = reach * (i + random.nextFloat()) / puffs;
                // pushed back by the player velocity so fast movement doesnt outrun the flame
                float puffTrail = (i + random.nextFloat()) / puffs;
                player.level().addParticle(CosmosParticles.THRUSTER.get(),
                        position.x + spray.x * puffOffset - velocity.x * puffTrail,
                        position.y + spray.y * puffOffset - velocity.y * puffTrail,
                        position.z + spray.z * puffOffset - velocity.z * puffTrail,
                        spray.x * puffSpeed + velocity.x * VELOCITY_INHERIT+random.nextGaussian() * JITTER,
                        spray.y*puffSpeed + velocity.y * VELOCITY_INHERIT + random.nextGaussian()*JITTER,
                        spray.z * puffSpeed+velocity.z * VELOCITY_INHERIT + random.nextGaussian() * JITTER);
            }
        }
    }
    // braking: with no input or while stabilizing add a push against the current velocity so the front nozzles fire to slow you down
    private static Vector3f getPush(SpaceSuitMovementCapability suitMovement, Vector3f velocity) {
        Vector3f push = new Vector3f(suitMovement.getThrust());

        if (suitMovement.isBoosting()){
            push.mul(BOOST_GAIN);
        }
        float speed = velocity.length();
        boolean idle = push.lengthSquared() < IDLE_PUSH * IDLE_PUSH;

        if((idle || suitMovement.isStabilizing()) && speed > BRAKE_MIN_SPEED) {
            float gain = suitMovement.isStabilizing() ? STABILIZE_GAIN : BRAKE_GAIN;
            push.fma(-Math.min(speed * gain, 1.0F) / speed, velocity);
        }
        return push;
    }
    // quaternion delta to axis * angle vector. flips the sign when w < 0 so it takes the short way round
    private static Vector3f getSpin(Quaternionf delta) {
        float sinHalfAngle=Mth.sqrt(delta.x * delta.x + delta.y*delta.y + delta.z * delta.z);

        if (sinHalfAngle < 1.0E-6F) return new Vector3f();
        float angle = 2.0F * (float) Math.atan2(sinHalfAngle, Math.abs(delta.w));
        float scale=angle / sinHalfAngle*(delta.w < 0.0F ? -1.0F : 1.0F);
        return new Vector3f(delta.x * scale, delta.y * scale, delta.z * scale);
    }
    private static Quaternionf getFrame(Player player, SpaceSuitMovementCapability suitMovement, float partialTick) {
        float bodyYawDegrees = Mth.rotLerp(partialTick, player.yBodyRotO, player.yBodyRot);
        return suitMovement.getBodyRot(partialTick).rotateY(Mth.PI - bodyYawDegrees * Mth.DEG_TO_RAD).normalize();
    }
    private static Vector3f getOrigin(Player player, SpaceSuitMovementCapability suitMovement) {
        Vec3 pivot  = SpaceSuitGeometry.getBodyPivot(player, 0.0F);

        Vector3f anchor = new Vector3f(0.0F, (float) -SpaceSuitGeometry.getBodyAnchorY(player), 0.0F)
                .rotate(suitMovement.getBodyRot(0.0F));
        return new Vector3f(
                (float) (player.xo + pivot.x) + anchor.x,
                (float) (player.yo + pivot.y) + anchor.y,
                (float) (player.zo + pivot.z) + anchor.z);
    }
    // model space has y pointing down and x mirrored, so flip them
    private static Vector3f toLocal(Vector3f model){
        return new Vector3f(-model.x * MODEL_SCALE, MODEL_FLOOR - model.y * MODEL_SCALE, model.z * MODEL_SCALE);
    }
    private static Nozzle nozzle(float xValue, float yValue, float zValue, float normalX, float normalY, float normalZ, float lift, float reach){
        return new Nozzle(new Vector3f(xValue, yValue, zValue), new Vector3f(normalX, normalY, normalZ), lift, reach);
    }
}
