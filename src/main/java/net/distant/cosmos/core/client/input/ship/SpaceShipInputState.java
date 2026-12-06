package net.distant.cosmos.core.client.input.ship;

import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;

public final class SpaceShipInputState {

    private static final float STICK_GAIN = 0.15F;
    private static final float STICK_LIMIT = 1.0F;
    private static final float STICK_CARRY = 0.3F;
    private static final float STICK_DEADZONE = 0.01F;
    private static final float STICK_FORGIVE = 0.06F;
    private static final float STICK_CURVE = 1.4F;
    private static final float RECENTRE = 0.25F;
    private static final float RECENTRE_SNAP = 0.05F;
    private static final int AWAY_RESET_TICKS = 400;

    private static float pendingRoll;
    private static float pendingPitch;
    private static float stickRoll;
    private static float stickPitch;
    private static boolean freeLook;
    private static int away;

    private SpaceShipInputState(){
    }

    public static void addLook(float yawDegrees, float pitchDegrees) {
        pendingRoll -= yawDegrees;
        pendingPitch -= pitchDegrees;
    }

    public static float getRoll(){
        return shape(stickRoll);
    }

    public static float getPitch() {
        return shape(stickPitch);
    }

    public static void advance() {
        stickRoll = step(stickRoll, pendingRoll);
        stickPitch = step(stickPitch, pendingPitch);
        pendingRoll = 0.0F;
        pendingPitch = 0.0F;
    }

    public static boolean isFreeLook() {
        return freeLook;
    }

    public static void toggleFreeLook(Player player){
        freeLook = !freeLook;
        player.displayClientMessage(Component.translatable(
                freeLook ? "message.cosmos.free_look.on" : "message.cosmos.free_look.off"), true);
    }

    public static void recentre(Player player) {
        if(freeLook){
            return;
        }

        float yaw = Mth.wrapDegrees(player.getYRot());
        player.yRotO += yaw - player.getYRot();
        player.setYRot(settle(yaw));
        player.setXRot(settle(player.getXRot()));
    }

    public static void board() {
        away = 0;
    }

    public static void leave() {
        away++;

        if (away > AWAY_RESET_TICKS){
            reset();
        }
    }

    public static void reset() {
        away = 0;
        pendingRoll = 0.0F;
        pendingPitch = 0.0F;
        stickRoll = 0.0F;
        stickPitch = 0.0F;
        freeLook = false;
    }

    private static float step(float stick, float pending) {
        float nextSmoothedInput = Mth.clamp(stick * STICK_CARRY + pending * STICK_GAIN, -STICK_LIMIT, STICK_LIMIT);
        return Math.abs(nextSmoothedInput) < STICK_DEADZONE ? 0.0F : nextSmoothedInput;
    }

    private static float shape(float stick) {
        float magnitude = Math.min(Math.abs(stick), 1.0F);

        if (magnitude <= STICK_FORGIVE) {
            return 0.0F;
        }

        float scaled = (magnitude - STICK_FORGIVE) / (1.0F - STICK_FORGIVE);

        return Math.copySign((float) Math.pow(scaled, STICK_CURVE), stick);
    }

    private static float settle(float heldInput){
        float nextSmoothedInput = heldInput * (1.0F - RECENTRE);
        return Math.abs(nextSmoothedInput) < RECENTRE_SNAP ? 0.0F : nextSmoothedInput;
    }
}
