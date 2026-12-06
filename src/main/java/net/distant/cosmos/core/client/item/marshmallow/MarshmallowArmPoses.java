package net.distant.cosmos.core.client.item.marshmallow;

import static net.distant.cosmos.core.client.item.marshmallow.MarshmallowOnAStickClientExtensions.*;

import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;

final class MarshmallowArmPoses {

    private MarshmallowArmPoses(){}

    private static final float EAT_ARM_CHEW_AMP_DEG = 6f;
    private static final float EAT_ARM_PITCH_DEG = -50f;
    private static final float EAT_ARM_ROLL_DEG = 90f;
    private static final float EAT_ARM_YAW_DEG = 0f;
    private static final float EAT_DURATION = 16f;
    private static final float ROAST_ARM_PITCH_DEG=-50f;
    private static final float ROAST_ARM_ROLL_DEG = 90f;
    private static final float ROAST_ARM_SWAY_DEG = 1.6f;
    private static final float ROAST_ARM_YAW_DEG = -10f;

    static void applyRoasting(HumanoidModel<?> model, LivingEntity entity, HumanoidArm arm) {
        ModelPart armPart = arm == HumanoidArm.RIGHT ? model.rightArm : model.leftArm;
        int side = arm == HumanoidArm.RIGHT ? 1 : -1;

        InteractionHand hand = arm == entity.getMainArm() ? InteractionHand.MAIN_HAND : InteractionHand.OFF_HAND;
        CompoundTag stickTag = entity.getItemInHand(hand).getTag();
        float ticksHeld = stickTag != null ? stickTag.getInt("TicksHeld") : ROAST_BLEND_TICKS;
        int roastedness = stickTag != null ? stickTag.getInt("Roastedness") : 0;

        float blend = MarshmallowEasing.easeInOutSine(MarshmallowEasing.progress(ticksHeld, 0f, ROAST_BLEND_TICKS));
        float time = entity.tickCount;
        float sway = Mth.sin((time / IDLE_ROLL_PERIOD) * Mth.TWO_PI) * ROAST_ARM_SWAY_DEG;

        // lerp from whatever the walk animation left the arm at, toward the held target pose
        armPart.xRot = Mth.lerp(blend, armPart.xRot, (float) Math.toRadians(ROAST_ARM_PITCH_DEG));
        armPart.yRot = Mth.lerp(blend, armPart.yRot, side*(float) Math.toRadians(ROAST_ARM_YAW_DEG));
        armPart.zRot = Mth.lerp(blend, armPart.zRot, side * (float) Math.toRadians(ROAST_ARM_ROLL_DEG + sway));

        if(roastedness > CHARRED_MAX_ROAST) {
            float intensity = Mth.clamp((float) (roastedness - CHARRED_MAX_ROAST) / (MAX_ROAST - CHARRED_MAX_ROAST), 0f, 1f);
            intensity *= intensity;
            armPart.xRot += Mth.sin((time / QUIVER_FREQ) * Mth.TWO_PI)*0.05f * intensity;
            armPart.zRot += side * Mth.sin((time / QUIVER_FREQ) * Mth.TWO_PI + 0.9f) * 0.06f * intensity;
        }
    }

    // tilted angle, same as the vanilla eating pose
    static void applyEating(HumanoidModel<?> model, LivingEntity entity, HumanoidArm arm) {
        ModelPart armPart = arm == HumanoidArm.RIGHT ? model.rightArm : model.leftArm;
        int side=arm == HumanoidArm.RIGHT ? 1 : -1;

        InteractionHand hand = arm == entity.getMainArm() ? InteractionHand.MAIN_HAND : InteractionHand.OFF_HAND;
        CompoundTag stickTag = entity.getItemInHand(hand).getTag();
        float ticksHeld = stickTag != null ? stickTag.getInt("TicksHeld") : EAT_BLEND_TICKS;
        float blend = MarshmallowEasing.easeInOutSine(MarshmallowEasing.progress(ticksHeld, 0f, EAT_BLEND_TICKS));

        // bite shake nudges the arm a bit further forward on each chew, then springs back
        float remaining = entity.getUseItemRemainingTicks();
        float factor=remaining / EAT_DURATION;
        float shake = 0f;
        if(factor < 0.8f) {
            shake = Mth.abs(Mth.cos(remaining / EAT_CHEW_FREQ * Mth.PI))
                    * (float) Math.toRadians(EAT_ARM_CHEW_AMP_DEG);
        }
        armPart.xRot = Mth.lerp(blend, armPart.xRot, (float) Math.toRadians(EAT_ARM_PITCH_DEG) - shake);
        armPart.yRot = Mth.lerp(blend, armPart.yRot, side * (float) Math.toRadians(EAT_ARM_YAW_DEG));
        armPart.zRot = Mth.lerp(blend, armPart.zRot, side * (float) Math.toRadians(EAT_ARM_ROLL_DEG));
    }
}
