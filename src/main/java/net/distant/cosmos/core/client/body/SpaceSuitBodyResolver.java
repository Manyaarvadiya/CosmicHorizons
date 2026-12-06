package net.distant.cosmos.core.client.body;

import net.distant.cosmos.core.suit.SpaceSuitGeometry;
import net.distant.cosmos.core.capability.suit.SpaceSuitMovementCapability;
import net.distant.cosmos.core.capability.suit.SpaceSuitMovementProvider;
import net.distant.cosmos.core.suit.collision.SpaceSuitCollision;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;

public class SpaceSuitBodyResolver {
    private static final double PUSH_LIMIT = 0.08D;

    private static final double SHOVE_BUDGET = 0.12D;
    private static final int SHOVE_PASSES = 6;

    private static final int TURN_STEPS = 10;

    // snapshot of everything that changes when the suit rotates. angles array order: yRot yRotO xRot xRotO head headO body bodyO
    public record BodyState(Vec3 position, Quaternionf bodyRot, Quaternionf bodyRotO, Quaternionf targetRot,
                            float proneAngle,float[] angles, boolean clear) {}
    public static BodyState captureState(Player player) {
        return player.getCapability(SpaceSuitMovementProvider.CAPABILITY)
                .map(suitCap -> snapshot(player, suitCap, !SpaceSuitCollision.isBlocked(player, suitCap.isSwimming())))
                .orElse(null);
    }
    private static BodyState snapshot(Player player, SpaceSuitMovementCapability suitCap, boolean clear) {
        return new BodyState(
                player.position(),
                new Quaternionf(suitCap.getBodyRot()),
                new Quaternionf(suitCap.getBodyRotO()),
                new Quaternionf(suitCap.getTargetRot()),
                suitCap.getProneAngle(),
                new float[]{
                        player.getYRot(), player.yRotO, player.getXRot(), player.xRotO,
                        player.yHeadRot, player.yHeadRotO, player.yBodyRot, player.yBodyRotO},
                clear);
    }
    // if the suit box is stuck in a block: shove it out in small steps first. if that didnt work, or shoved too far, undo it and turn back toward the last clear rotation instead
    public static boolean resolveBody(Player player, BodyState capturedState){
        boolean reverted = player.getCapability(SpaceSuitMovementProvider.CAPABILITY).map(suitCap -> {
            boolean swimming = suitCap.isSwimming();

            if (!SpaceSuitCollision.isBlocked(player,swimming)) return false;
            boolean clear = capturedState != null && capturedState.clear();
            Vec3 origin = player.position();
            double spent = shove(player, swimming);
            boolean resolved = !SpaceSuitCollision.isBlocked(player, swimming);
            boolean turned = clear && (!resolved || spent > SHOVE_BUDGET);
            if (turned){
                translate(player, origin.subtract(player.position()));
                turnToward(player, suitCap, capturedState);
            }
            return turned;
        }).orElse(false);
        SpaceSuitGeometry.refreshBox(player);
        return reverted;
    }
    private static double shove(Player player, boolean swimming){
        double spent = 0.0D;

        for (int i=0; i < SHOVE_PASSES; i++) {
            Vec3 push = limitPush(SpaceSuitCollision.depenetrate(player, swimming));
            if(push.lengthSqr() == 0.0D) break;
            translate(player, push);
            spent += push.length();
        }
        return spent;
    }
    private static void translate(Player player, Vec3 offset){
        player.setPos(player.position().add(offset));

        player.xo += offset.x;
        player.yo += offset.y;
        player.zo += offset.z;
        player.xOld += offset.x;
        player.yOld += offset.y;

        player.zOld += offset.z;
    }
    // binary search between the old rotation and the new one for the biggest blend thats not blocked. 10 steps is plenty
    private static void turnToward(Player player, SpaceSuitMovementCapability suitCap, BodyState fromState) {
        BodyState toState = snapshot(player, suitCap, false);

        float lowT = 0.0F;
        float highT = 1.0F;

        for (int i = 0; i < TURN_STEPS; i++) {
            float midT = (lowT + highT) * 0.5F;
            blendState(player, suitCap, fromState, toState, midT);

            if(!SpaceSuitCollision.isBlocked(player, suitCap.isSwimming())) {
                lowT = midT;
            }else{
                highT = midT;
            }
        }

        blendState(player, suitCap, fromState, toState, lowT);
    }
    private static void blendState(Player player, SpaceSuitMovementCapability suitCap, BodyState fromState, BodyState toState, float amount){
        suitCap.getBodyRot().set(fromState.bodyRot()).slerp(toState.bodyRot(), amount).normalize();
        suitCap.getBodyRotO().set(fromState.bodyRotO()).slerp(toState.bodyRotO(), amount).normalize();

        suitCap.getTargetRot().set(fromState.targetRot()).slerp(toState.targetRot(), amount).normalize();
        suitCap.setProneAngle(Mth.lerp(amount, fromState.proneAngle(), toState.proneAngle()));
        float[] fromAngles = fromState.angles();
        float[] toAngles = toState.angles();
        player.setYRot(Mth.lerp(amount, fromAngles[0], toAngles[0]));

        player.yRotO = Mth.lerp(amount, fromAngles[1], toAngles[1]);
        player.setXRot(Mth.lerp(amount, fromAngles[2], toAngles[2]));
        player.xRotO = Mth.lerp(amount, fromAngles[3], toAngles[3]);
        player.yHeadRot = Mth.lerp(amount, fromAngles[4], toAngles[4]);
        player.yHeadRotO = Mth.lerp(amount, fromAngles[5], toAngles[5]);
        player.yBodyRot = Mth.lerp(amount, fromAngles[6], toAngles[6]);
        player.yBodyRotO = Mth.lerp(amount, fromAngles[7], toAngles[7]);
    }
    // caps how far one push can move you, otherwise a deep overlap teleports you across the block
    public static Vec3 limitPush(Vec3 push) {
        double reach = push.length();
        return reach > PUSH_LIMIT ? push.scale(PUSH_LIMIT / reach) : push;
    }
}
