package net.distant.cosmos.core.client.render.entity;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.world.entity.item.ItemEntity;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.Map;
import java.util.Random;
import java.util.WeakHashMap;

// client only look for items flying around in space, the entity itself never knows about this
public final class ItemTumble {

    private static final float SPEED_MIN = 0.15f; // rad per tick
    private static final float SPEED_MAX = 0.40f;
    private static final float DRIFT_DECAY = 0.975f;
    private static final float STOP_DECAY = 0.75f;
    private static final float DEAD = 0.006f;

    private static final Map<ItemEntity, State> states = new WeakHashMap<>(); // weak so removed items dont pile up

    private static final class State {
        Quaternionf prev = new Quaternionf();
        Quaternionf cur = new Quaternionf();
        Vector3f axis = new Vector3f(0, 1, 0);
        float speed;
        int tick = Integer.MIN_VALUE;
    }

    private ItemTumble() {}

    public static void apply(ItemEntity item, float partialTick, PoseStack poseStack, Vector3f pivot) {
        State tumbleState = states.get(item);
        if (tumbleState == null) {
            tumbleState = start(item);
            states.put(item, tumbleState);
        }

        if (tumbleState.tick != item.tickCount) {
            int steps = tumbleState.tick == Integer.MIN_VALUE ? 1 : Math.max(1, Math.min(5, item.tickCount - tumbleState.tick));
            for (int i = 0; i < steps; i++) step(item, tumbleState);
            tumbleState.tick = item.tickCount;
        }

        Quaternionf tumbleRotation = tumbleState.prev.slerp(tumbleState.cur, partialTick, new Quaternionf());
        // pivot = ground display translation, which is where the model middle really is
        poseStack.translate(pivot.x, pivot.y, pivot.z);
        poseStack.mulPose(tumbleRotation);
        poseStack.translate(-pivot.x, -pivot.y, -pivot.z);
    }

    private static State start(ItemEntity item) {
        State tumbleState = new State();
        Random rng = new Random(item.getUUID().getLeastSignificantBits());

        tumbleState.axis.set(rng.nextFloat() * 2-1, rng.nextFloat() * 2 - 1, rng.nextFloat() * 2 - 1);
        if(tumbleState.axis.lengthSquared() < 1.0E-4F) tumbleState.axis.set(0, 1, 0);
        tumbleState.axis.normalize();

        // something that just sits there should not start spinning
        boolean moving = item.getDeltaMovement().lengthSqr() > 4.0E-4D;
        tumbleState.speed = moving ? SPEED_MIN + rng.nextFloat() * (SPEED_MAX - SPEED_MIN) : 0.0F;

        tumbleState.cur.rotationAxis(rng.nextFloat() * 6.2831855F, tumbleState.axis);
        tumbleState.prev.set(tumbleState.cur);
        return tumbleState;
    }

    private static void step(ItemEntity item, State tumbleState) {
        tumbleState.prev.set(tumbleState.cur);
        if (tumbleState.speed == 0.0F) return;

        boolean stopped = item.onGround() || item.getDeltaMovement().lengthSqr() < 1.0E-4D;
        tumbleState.speed *= stopped ? STOP_DECAY : DRIFT_DECAY;
        if(tumbleState.speed < DEAD) {
            tumbleState.speed = 0.0F;
            return;
        }
        tumbleState.cur.rotateAxis(tumbleState.speed, tumbleState.axis).normalize();
    }
}
