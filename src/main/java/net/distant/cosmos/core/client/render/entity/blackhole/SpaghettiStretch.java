package net.distant.cosmos.core.client.render.entity.blackhole;

import com.mojang.blaze3d.vertex.PoseStack;
import net.distant.cosmos.core.physics.Easing;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.item.FallingBlockEntity;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;

// stretches the blocks flying into the blackhole like spaghetti
public final class SpaghettiStretch {

    private static final double MIN_DIRECTION_SPEED = 0.05;
    private static final double MIN_STRETCH_SPEED = 0.2;
    private static final double FULL_STRETCH_SPEED = 1.3;
    private static final float MIN_VISIBLE_STRETCH = 1.02f;
    private static final float RAMP_TICKS = 5f; // ticks to ease the stretch in after the block spawns
    private static final float MAX_EXTRA_STRETCH = 0.8f;
    private static final float ALIGN_STRETCH = 0.3f;
    private static final float HALF_BLOCK = 0.5f;

    // reused every call
    private static final Quaternionf alignment = new Quaternionf();
    private static final Quaternionf orientation = new Quaternionf();

    private SpaghettiStretch(){}

    // true if the pose got pushed - call restore after drawing
    // stretch along the velocity and squeeze the sides by 1/sqrt(stretch) so the volume stays kinda the same
    public static boolean apply(FallingBlockEntity ent, PoseStack poseStack, float partialTick){
        if (!ent.isNoGravity() || ent.isSilent()) return false;


        Vec3 velocity = ent.getDeltaMovement();
        double speed = velocity.length();
        if(speed < MIN_DIRECTION_SPEED) return false;

        double speedRatio = Mth.clamp((speed - MIN_STRETCH_SPEED) / (FULL_STRETCH_SPEED - MIN_STRETCH_SPEED), 0.0, 1.0);
        float rampProgress = Easing.easeOut(Mth.clamp((ent.time + partialTick) / RAMP_TICKS, 0f, 1f));

        float stretch = 1f + MAX_EXTRA_STRETCH * Easing.easeOut((float) speedRatio) * rampProgress;
        // cant stretch longer than the distance it already flew, or it would start inside the spawn point
        stretch = Math.min(stretch, 1f + travelled(ent));
        if (stretch < MIN_VISIBLE_STRETCH) return false;

        float squeeze = 1f / Mth.sqrt(stretch);
        float turnAmt = Easing.smootherrrstep(Mth.clamp((stretch - 1f) / ALIGN_STRETCH, 0f, 1f));

        float inverseSpeed = (float) (1.0 / speed);
        float dirX = (float) velocity.x * inverseSpeed;
        //System.out.println(dirX);
        float dirY = (float) velocity.y * inverseSpeed;
        float dirZ = (float) velocity.z * inverseSpeed;

        // rotation from up (the stretch axis) to the velocity direction. slerp by turn so it eases in instead of snapping
        alignment.rotationTo(0f, 1f, 0f, dirX, dirY, dirZ);
        orientation.identity().slerp(alignment,turnAmt);

        poseStack.pushPose();
        poseStack.translate(dirX * HALF_BLOCK, HALF_BLOCK + dirY * HALF_BLOCK, dirZ*HALF_BLOCK);
        poseStack.mulPose(orientation);
        poseStack.scale(squeeze, stretch, squeeze);
        // shift back so the block ends up where it was before the scale
        poseStack.translate(0f, -1f, 0f);
        return true;
    }

    public static void restore(PoseStack poseStack) {
        poseStack.popPose();
    }
    private static float travelled(FallingBlockEntity ent) {
        BlockPos start = ent.getStartPos();
        double offX = ent.getX() - (start.getX() + 0.5);
        double offY = ent.getY() - start.getY();
        double offZ = ent.getZ() - (start.getZ() + 0.5);
        return (float) Math.sqrt(offX * offX + offY * offY + offZ * offZ);
    }
}