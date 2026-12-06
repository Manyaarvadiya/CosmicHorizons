package net.distant.cosmos.core.client.suit;

import net.distant.cosmos.CosmosMod;
import net.distant.cosmos.core.suit.SpaceSuitGeometry;
import net.distant.cosmos.core.suit.SpaceSuitMovement;
import net.distant.cosmos.core.capability.suit.SpaceSuitMovementProvider;
import net.distant.cosmos.core.client.body.SpaceSuitBodyControl;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.joml.Vector4f;

@Mod.EventBusSubscriber(modid = CosmosMod.MODID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = {Dist.CLIENT})
public class SpaceSuitSway {
    // each group is a speed plus how far the limb leans for it. fiddly, everything feeds into everything
    private static final float PITCH_SPEED = 0.9F;
    private static final float PITCH_TURN = 3.0F;

    private static final float TWIST_TURN=3.5F;

    private static final float SIDE_SPEED = 0.9F;
    private static final float SIDE_ROLL = 3.0F;

    private static final float LOOK_YAW = 1.6F;
    private static final float LOOK_PITCH = 1.4F;
    private static final float SPREAD_UP = 0.5F;
    private static final float SPREAD_DOWN = 0.85F;

    private static final float ARM_FORWARD = -0.2F;
    private static final float ARM_OUT = 0.2F;
    private static final float ARM_PITCH = 0.75F;
    private static final float ARM_TWIST = 0.55F;
    private static final float ARM_SIDE = 0.63F;
    private static final float ARM_SPREAD=0.66F;

    private static final float LEG_BACK = 0.1F;
    private static final float LEG_OUT = 0.08F;
    private static final float LEG_PITCH = 0.62F;
    private static final float LEG_TWIST = 0.55F;
    private static final float LEG_SIDE = 0.55F;
    private static final float LEG_SPREAD = 0.33F;

    private static final float CRAWL_STRIDE = 0.9F;
    private static final float CRAWL_REACH = 2.5F;
    private static final float CRAWL_ARM = 0.38F;
    private static final float CRAWL_LEG = 0.33F;
    private static final float CRAWL_SPREAD = 0.09F;
    private static final float CRAWL_HEAD = -0.7853982F;

    private static final float DRIFT_SPEED = 0.06F;
    private static final float DRIFT_AMOUNT = 0.055F;

    private static final float KICK_SPEED = 0.11F;
    private static final float KICK_AMOUNT = 0.07F;

    @SubscribeEvent
    public static void tick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !event.side.isClient()) return;
        Player player = event.player;
        player.getCapability(SpaceSuitMovementProvider.CAPABILITY).ifPresent(suitMovement -> {
            if(!SpaceSuitMovement.isActive(player)) {
                suitMovement.resetSway();
                return;
            }
            player.walkAnimation.setSpeed(0.0F);

            player.walkAnimation.update(0.0F, 1.0F);

            if (suitMovement.isSwimming()) SpaceSuitBodyControl.alignBody(player, 1.0F);
            float crawlSpeed = 0.0F;
            if (suitMovement.isSwimming()) {
                Vector3f look = new Vector3f(0.0F, 0.0F, -1.0F).rotate(SpaceSuitGeometry.getViewRotation(player, 1.0F));
                crawlSpeed = (float) ((player.getX() - player.xo) * look.x
                        + (player.getY() - player.yo)*look.y
                        + (player.getZ() - player.zo) * look.z);
            }

            suitMovement.tickCrawl(crawlSpeed, CRAWL_STRIDE, CRAWL_REACH);
            Vector3f velocity = new Vector3f(
                    (float) (player.getX() - player.xo),
                    (float) (player.getY() - player.yo),
                    (float) (player.getZ() - player.zo));
            velocity.rotate(suitMovement.getBodyRot().conjugate(new Quaternionf())).rotateY(player.yBodyRot * Mth.DEG_TO_RAD);

            Quaternionf body = new Quaternionf(suitMovement.getBodyRot()).rotateY(-player.yBodyRot * Mth.DEG_TO_RAD);
            Quaternionf delta = suitMovement.takeBodyDelta(body);
            float scale = delta.w < 0.0F ? -2.0F : 2.0F;
            float yawRate = -Mth.wrapDegrees(player.getYRot() - player.yRotO) * Mth.DEG_TO_RAD
                    - suitMovement.takeLookYaw()*Mth.DEG_TO_RAD*LOOK_YAW;
            float pitchRate = -suitMovement.takeLookPitch() * Mth.DEG_TO_RAD*LOOK_PITCH;

            float spread = velocity.y > 0.0F ? -velocity.y * SPREAD_UP : -velocity.y * SPREAD_DOWN;
            Vector4f target = new Vector4f(
                    Mth.clamp(velocity.z*PITCH_SPEED - delta.x * scale*PITCH_TURN + pitchRate, -0.7F, 0.7F),
                    Mth.clamp((delta.y * scale + yawRate) * TWIST_TURN, -0.6F, 0.6F),
                    Mth.clamp(velocity.x * SIDE_SPEED + delta.z * scale * SIDE_ROLL, -0.6F, 0.6F),
                    Mth.clamp(spread, -0.35F, 0.6F));
            if(!target.isFinite()) {
                suitMovement.resetSway();
                return;
            }

            suitMovement.tickSway(target);
        });
    }
    public static void apply(HumanoidModel<?> model, Player player, float ageInTicks) {
        player.getCapability(SpaceSuitMovementProvider.CAPABILITY).ifPresent(suitMovement -> {
            float partialTick = Mth.clamp(ageInTicks - player.tickCount, 0.0F, 1.0F);

            Vector4f sway = suitMovement.getSway(partialTick);
            float drift = Mth.sin(ageInTicks * DRIFT_SPEED) * DRIFT_AMOUNT;
            float kick = Mth.sin(ageInTicks*KICK_SPEED) * KICK_AMOUNT;
            model.rightArm.xRot += ARM_FORWARD + sway.x * ARM_PITCH + sway.y * ARM_TWIST + drift;
            model.leftArm.xRot += ARM_FORWARD + sway.x * ARM_PITCH - sway.y * ARM_TWIST - drift;
            model.rightArm.zRot += ARM_OUT + sway.z * ARM_SIDE + sway.w*ARM_SPREAD-drift;

            model.leftArm.zRot += -ARM_OUT + sway.z * ARM_SIDE - sway.w * ARM_SPREAD + drift;
            model.rightLeg.xRot += LEG_BACK + sway.x*LEG_PITCH + sway.y * LEG_TWIST + kick;
            model.leftLeg.xRot += LEG_BACK + sway.x*LEG_PITCH - sway.y * LEG_TWIST - kick;
            model.rightLeg.zRot += LEG_OUT + sway.z * LEG_SIDE + sway.w * LEG_SPREAD;
            model.leftLeg.zRot += -LEG_OUT + sway.z * LEG_SIDE - sway.w*LEG_SPREAD;
            float phase = suitMovement.getCrawlPhase(partialTick);

            float amount=suitMovement.getCrawlAmount(partialTick);
            float swing = Mth.cos(phase) * amount;
            float crawlSpread = Math.abs(Mth.sin(phase)) * amount * CRAWL_SPREAD;
            model.rightArm.xRot += swing * CRAWL_ARM;
            model.leftArm.xRot -= swing*CRAWL_ARM;
            model.rightLeg.xRot -= swing * CRAWL_LEG;

            model.leftLeg.xRot += swing * CRAWL_LEG;
            model.rightArm.zRot += crawlSpread;
            model.leftArm.zRot -= crawlSpread;
            model.rightLeg.zRot += crawlSpread;
            model.leftLeg.zRot -= crawlSpread;
            float prone = suitMovement.getProneAngle();

            if(prone > 0.0F) {
                float pitch = model.head.xRot - prone;
                float lookUp=Mth.clamp(-(pitch * Mth.RAD_TO_DEG+90.0F) / 90.0F, 0.0F, 1.0F);
                if(lookUp > 0.0F){
                    pitch = Mth.lerp(prone / Mth.HALF_PI, pitch, Mth.lerp(lookUp, -Mth.HALF_PI, CRAWL_HEAD));
                }
                model.head.xRot = pitch;
                model.hat.copyFrom(model.head);
            }
        });
    }
}
