package net.distant.cosmos.core.client.item.marshmallow;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.client.extensions.common.IClientItemExtensions;

public class MarshmallowOnAStickClientExtensions implements IClientItemExtensions {

    // blend durations (ticks) for easing into/out of each pose
    static final float ROAST_BLEND_TICKS = 10f;
    static final float EAT_BLEND_TICKS = 8f;
    private static final float RELEASE_BLEND_TICKS = 10f;

    private static final float ROAST_SWING_HOLD = 0.25f;
    private static final float ROAST_TIP_LIFT_DEG = 28f;
    private static final float ROAST_RIGHT_NUDGE = 0.07f;
    private static final float ROAST_MARSHMALLOW_SHOW_DEG = 40f;

    // idle sway while roasting so the stick isn't perfectly static
    private static final float IDLE_BOB_PERIOD = 100f, IDLE_BOB_AMP = 0.014f;
    private static final float IDLE_DRIFT_PERIOD = 163f, IDLE_DRIFT_AMP = 0.006f;
    static final float IDLE_ROLL_PERIOD = 130f, IDLE_ROLL_AMP = 2.4f;
    private static final float IDLE_PITCH_PERIOD = 220f, IDLE_PITCH_AMP = 0.8f;

    // shake applied once the marshmallow is charred
    static final float QUIVER_FREQ = 3.5f;
    private static final float QUIVER_MAX_AMP_T = 0.018f;
    private static final float QUIVER_MAX_AMP_R = 3.2f;
    static final int CHARRED_MAX_ROAST = 180;
    static final int MAX_ROAST = 200;

    // 3rd-person arm angles - roasting reaches forward and down toward the fire

    // 3rd-person eating arm - raised in front of the face, not over the head, so the
    // marshmallow doesn't clip into the player's model

    // 1st-person eating pose
    private static final float EAT_PITCH_DEG = -68f;
    private static final float EAT_YAW_DEG = 38f;
    private static final float EAT_ROLL_DEG = 18f;
    private static final float EAT_TRANS_X = 0.16f;
    private static final float EAT_TRANS_Y = 0.10f;
    private static final float EAT_TRANS_Z = 0.28f;
    private static final float EAT_SNAP_Z = 0.10f;
    private static final float EAT_CHEW_AMP = 0.018f;
    static final float EAT_CHEW_FREQ = 4.5f;

    private static final HumanoidModel.ArmPose ROASTING_ARM_POSE = HumanoidModel.ArmPose.create(
            "cosmos_roasting", false, MarshmallowArmPoses::applyRoasting);

    private static final HumanoidModel.ArmPose EATING_ARM_POSE = HumanoidModel.ArmPose.create(
            "cosmos_eating_stick", false, MarshmallowArmPoses::applyEating);

    private float releaseTimer = 0f;
    private float releaseBlendSnapshot = 0f;
    private long lastNanoTime = 0L;
    private boolean wasRoasting = false;
    private int lastRoastedness = 0;
    private float clientTicksHeld = 0f;

    @Override
    public HumanoidModel.ArmPose getArmPose(LivingEntity entityLiving, InteractionHand hand, ItemStack itemStack) {
        CompoundTag stickTag = itemStack.getTag();
        if(stickTag != null && stickTag.getBoolean("isRoasting")) return ROASTING_ARM_POSE;
        if (entityLiving.isUsingItem() && entityLiving.getUsedItemHand() == hand) return EATING_ARM_POSE;
        return null;
    }

    @Override
    public boolean applyForgeHandTransform(PoseStack poseStack, LocalPlayer player, HumanoidArm arm,
                                           ItemStack stack, float partialTick,
                                           float equipProgress, float swingProgress){
        CompoundTag stickTag = stack.getTag();
        boolean isRoasting = stickTag != null && stickTag.getBoolean("isRoasting");
        lastRoastedness = stickTag != null ? stickTag.getInt("Roastedness") : 0;

        long nowNano = System.nanoTime();
        float deltaTicks = lastNanoTime != 0L ? (nowNano - lastNanoTime) / 1_000_000_000f * 20f : 0f;
        lastNanoTime = nowNano;

        if (isRoasting){
            clientTicksHeld = Math.min(clientTicksHeld + deltaTicks, ROAST_BLEND_TICKS + 10f);
        }
        if (wasRoasting && !isRoasting) {
            releaseBlendSnapshot = MarshmallowEasing.easeInOutSine(MarshmallowEasing.progress(clientTicksHeld, 0f, ROAST_BLEND_TICKS));
            releaseTimer = RELEASE_BLEND_TICKS;
            clientTicksHeld = 0f;
        }
        wasRoasting = isRoasting;

        if (!isRoasting && releaseTimer > 0f) {
            releaseTimer = Math.max(0f, releaseTimer - deltaTicks);
        }

        float time = player.tickCount + partialTick;

        if (isRoasting){
            applyRoastingTransform(poseStack, arm, clientTicksHeld, equipProgress, time);
        } else if (releaseTimer > 0f) {
            applyReleaseTransform(poseStack, arm, swingProgress, equipProgress);
        } else if(player.isUsingItem() && player.getUseItem() == stack && player.getUseItemRemainingTicks() > 0) {
            float ticksHeld=stickTag != null ? stickTag.getInt("TicksHeld")+partialTick : partialTick;
            applyEatingTransform(poseStack, player, arm, stack, partialTick, ticksHeld, equipProgress);
        }else {
            float factor = -0.4f * Mth.sin(Mth.sqrt(swingProgress) * Mth.PI);
            float swingLift = 0.2f * Mth.sin(Mth.sqrt(swingProgress) * (Mth.PI*2f));
            float swingPush = -0.2f * Mth.sin(swingProgress * Mth.PI);
            int side = arm == HumanoidArm.RIGHT ? 1 : -1;
            poseStack.translate(side*factor, swingLift, swingPush);
            applyItemArmTransform(poseStack, arm, equipProgress);
            if(swingProgress > 0f) applyItemArmAttackTransform(poseStack, arm, swingProgress);
        }

        applyBurntQuiver(poseStack, arm, time);
        return true;
    }

    private void applyRoastingTransform(PoseStack poseStack, HumanoidArm arm, float ticksHeld, float equipProgress, float time){
        float blend = MarshmallowEasing.easeInOutSine(MarshmallowEasing.progress(ticksHeld, 0f, ROAST_BLEND_TICKS));
        int side = arm == HumanoidArm.RIGHT ? 1 : -1;

        float factor = Mth.sin(ROAST_SWING_HOLD * ROAST_SWING_HOLD * Mth.PI);
        float swingSine = Mth.sin(Mth.sqrt(ROAST_SWING_HOLD) * Mth.PI);

        poseStack.translate(
                side * (-0.4f * Mth.sin(Mth.sqrt(ROAST_SWING_HOLD) * Mth.PI) + ROAST_RIGHT_NUDGE) * blend,
                0.2f * Mth.sin(Mth.sqrt(ROAST_SWING_HOLD) * (Mth.PI * 2f)) * blend,
                -0.2f*Mth.sin(ROAST_SWING_HOLD * Mth.PI) * blend);

        // fade idle sway in as the roasting pose settles, so it doesn't jolt on pickup
        float idleGate=blend * blend;
        poseStack.translate(
                side * Mth.sin((time / IDLE_DRIFT_PERIOD) * Mth.TWO_PI) * IDLE_DRIFT_AMP * idleGate,
                Mth.sin((time / IDLE_BOB_PERIOD) * Mth.TWO_PI) * IDLE_BOB_AMP * idleGate,
                0f);

        applyItemArmTransform(poseStack, arm, equipProgress);

        poseStack.mulPose(Axis.YP.rotationDegrees(side * (45f + factor * -20f) * blend + side * 45f * (1f - blend)));
        poseStack.mulPose(Axis.ZP.rotationDegrees(side * swingSine * -20f*blend));
        poseStack.mulPose(Axis.XP.rotationDegrees((swingSine * -80f + ROAST_TIP_LIFT_DEG) * blend));
        poseStack.mulPose(Axis.YP.rotationDegrees(side * -45f));

        float idleRoll=Mth.sin((time / IDLE_ROLL_PERIOD) * Mth.TWO_PI)*IDLE_ROLL_AMP * idleGate;
        float idlePitch = Mth.sin((time / IDLE_PITCH_PERIOD) * Mth.TWO_PI) * IDLE_PITCH_AMP*idleGate;
        poseStack.mulPose(Axis.XP.rotationDegrees(ROAST_MARSHMALLOW_SHOW_DEG * blend + idleRoll));
        poseStack.mulPose(Axis.ZP.rotationDegrees(side * idlePitch));
    }

    private void applyReleaseTransform(PoseStack poseStack, HumanoidArm arm, float swingProgress, float equipProgress) {
        // blends back from the roasting pose to the regular held pose when roasting ends
        float tickProgress = MarshmallowEasing.easeInOutSine(releaseTimer / RELEASE_BLEND_TICKS) * releaseBlendSnapshot;
        int side = arm == HumanoidArm.RIGHT ? 1 : -1;

        float factor=Mth.sin(ROAST_SWING_HOLD*ROAST_SWING_HOLD * Mth.PI);
        float swingSine = Mth.sin(Mth.sqrt(ROAST_SWING_HOLD) * Mth.PI);

        float roastX = -0.4f*Mth.sin(Mth.sqrt(ROAST_SWING_HOLD) * Mth.PI);
        float roastY = 0.2f*Mth.sin(Mth.sqrt(ROAST_SWING_HOLD) * (Mth.PI * 2f));
        float roastZ = -0.2f * Mth.sin(ROAST_SWING_HOLD * Mth.PI);

        float idleX = -0.4f*Mth.sin(Mth.sqrt(swingProgress)*Mth.PI);
        float idleY = 0.2f * Mth.sin(Mth.sqrt(swingProgress) * (Mth.PI*2f));
        float idleZ = -0.2f * Mth.sin(swingProgress*Mth.PI);
        poseStack.translate(
                side*Mth.lerp(tickProgress, idleX, roastX + ROAST_RIGHT_NUDGE),
                Mth.lerp(tickProgress, idleY, roastY),
                Mth.lerp(tickProgress, idleZ, roastZ));

        applyItemArmTransform(poseStack, arm, equipProgress);

        poseStack.mulPose(Axis.YP.rotationDegrees(side * (45f + factor * -20f) * tickProgress + side*45f * (1f - tickProgress)));
        poseStack.mulPose(Axis.ZP.rotationDegrees(side * swingSine * -20f * tickProgress));
        poseStack.mulPose(Axis.XP.rotationDegrees((swingSine * -80f + ROAST_TIP_LIFT_DEG)*tickProgress));
        poseStack.mulPose(Axis.YP.rotationDegrees(side * -45f));
        poseStack.mulPose(Axis.XP.rotationDegrees(ROAST_MARSHMALLOW_SHOW_DEG * tickProgress));

        if (swingProgress > 0f) applyItemArmAttackTransform(poseStack, arm, swingProgress);
    }

    private void applyBurntQuiver(PoseStack poseStack, HumanoidArm arm, float time) {
        if (lastRoastedness <= CHARRED_MAX_ROAST) return;
        float intensity = Mth.clamp(
                (float) (lastRoastedness - CHARRED_MAX_ROAST) / (MAX_ROAST - CHARRED_MAX_ROAST), 0f, 1f);
        intensity *= intensity;

        int side = arm == HumanoidArm.RIGHT ? 1 : -1;
        float shakeX = Mth.sin((time / QUIVER_FREQ) * Mth.TWO_PI) * QUIVER_MAX_AMP_T * intensity;
        float shakeY = Mth.sin((time / QUIVER_FREQ) * Mth.TWO_PI + 1.3f)*QUIVER_MAX_AMP_T * 0.6f * intensity;
        float rotateZ = Mth.sin((time / QUIVER_FREQ)*Mth.TWO_PI + 0.9f) * QUIVER_MAX_AMP_R * intensity;
        float rotateX = Mth.sin((time / QUIVER_FREQ) * Mth.TWO_PI + 2.1f) * QUIVER_MAX_AMP_R * 0.5f * intensity;

        poseStack.translate(side * shakeX, shakeY, 0f);
        poseStack.mulPose(Axis.ZP.rotationDegrees(side * rotateZ));
        poseStack.mulPose(Axis.XP.rotationDegrees(rotateX));
    }

    private void applyEatingTransform(PoseStack poseStack, LocalPlayer player, HumanoidArm arm,
                                      ItemStack stack, float partialTick, float ticksHeld, float equipProgress) {
        int side = arm == HumanoidArm.RIGHT ? 1 : -1;
        float remaining = (float) player.getUseItemRemainingTicks() - partialTick + 1f;
        float factor = remaining / (float) stack.getUseDuration();
        float snapF = 1f - (float) Math.pow(factor, 27.0);
        float entryBlend = MarshmallowEasing.easeInOutSine(MarshmallowEasing.progress(ticksHeld, 0f, EAT_BLEND_TICKS));

        float chewBob = 0f;
        if (factor < 0.8f){
            chewBob=Mth.abs(Mth.cos(remaining / EAT_CHEW_FREQ * Mth.PI)) * EAT_CHEW_AMP;
        }

        poseStack.translate(
                side * -EAT_TRANS_X * entryBlend,
                (EAT_TRANS_Y + chewBob)*entryBlend,
                (EAT_TRANS_Z + snapF * EAT_SNAP_Z) * entryBlend);

        applyItemArmTransform(poseStack, arm, equipProgress);
        poseStack.mulPose(Axis.YP.rotationDegrees(side * EAT_YAW_DEG * entryBlend));
        poseStack.mulPose(Axis.ZP.rotationDegrees(side * EAT_ROLL_DEG * entryBlend));
        poseStack.mulPose(Axis.XP.rotationDegrees((EAT_PITCH_DEG + snapF * -8f) * entryBlend));
    }

    private static void applyItemArmTransform(PoseStack poseStack, HumanoidArm arm, float equipProgress) {
        int side = arm == HumanoidArm.RIGHT ? 1 : -1;
        poseStack.translate(side * 0.56f, -0.52f + equipProgress * -0.6f, -0.72f);
    }

    private static void applyItemArmAttackTransform(PoseStack poseStack, HumanoidArm arm, float swingProgress) {
        int side = arm == HumanoidArm.RIGHT ? 1 : -1;
        float factor = Mth.sin(swingProgress * swingProgress * Mth.PI);
        float swingSine = Mth.sin(Mth.sqrt(swingProgress)*Mth.PI);
        poseStack.mulPose(Axis.YP.rotationDegrees(side * (45f + factor * -20f)));
        poseStack.mulPose(Axis.ZP.rotationDegrees(side * swingSine * -20f));
        poseStack.mulPose(Axis.XP.rotationDegrees(swingSine * -80f));
        poseStack.mulPose(Axis.YP.rotationDegrees(side * -45f));
    }

}