package net.distant.cosmos.api.suit;

import net.distant.cosmos.core.capability.suit.SpaceSuitMovementCapability;
import net.distant.cosmos.core.capability.suit.SpaceSuitMovementProvider;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.Optional;

public final class CosmosSuit {

    private CosmosSuit(){}

    public static Optional<SpaceSuitMovementCapability> state(Player player) {
        return player.getCapability(SpaceSuitMovementProvider.CAPABILITY).resolve();
    }

    public static boolean has(Player player){
        return state(player).isPresent();
    }

    public static void thrust(Player player, float xValue, float yValue, float zValue) {
        state(player).ifPresent(suitState -> suitState.setThrust(new Vector3f(xValue, yValue, zValue), suitState.isBoosting(), suitState.isStabilizing()));
    }

    public static void thrust(Player player, Vector3f direction, boolean boost, boolean stabilize) {
        state(player).ifPresent(suitState -> suitState.setThrust(direction, boost, stabilize));
    }

    public static Vector3f thrustOf(Player player) {
        return state(player).map(suitState -> new Vector3f(suitState.getThrust())).orElseGet(Vector3f::new);
    }

    public static void boost(Player player, boolean enabled){
        state(player).ifPresent(suitState -> suitState.setThrust(suitState.getThrust(), enabled, suitState.isStabilizing()));
    }

    public static void stabilize(Player player, boolean enabled) {
        state(player).ifPresent(suitState -> suitState.setThrust(suitState.getThrust(), suitState.isBoosting(), enabled));
    }

    public static void cut(Player player){
        state(player).ifPresent(SpaceSuitMovementCapability::resetThrust);
    }

    public static void impulse(Player player, double xValue, double yValue, double zValue){
        player.setDeltaMovement(player.getDeltaMovement().add(xValue, yValue, zValue));
        player.hurtMarked = true;
    }

    public static void impulse(Player player, Vec3 velocity) {
        impulse(player, velocity.x, velocity.y, velocity.z);
    }

    public static void setVelocity(Player player, Vec3 velocity) {
        player.setDeltaMovement(velocity);
        player.hurtMarked = true;
    }

    public static void orient(Player player, Quaternionf rotation) {
        state(player).ifPresent(suitState -> suitState.setBodyRot(rotation));
    }

    public static void orientNow(Player player, Quaternionf rotation) {
        state(player).ifPresent(suitState -> suitState.setBodyRotImmediate(rotation));
    }

    public static void turn(Player player, Quaternionf delta) {
        state(player).ifPresent(suitState -> suitState.turnBodyRot(delta));
    }

    public static Quaternionf orientation(Player player) {
        return state(player).map(suitState -> new Quaternionf(suitState.getBodyRot())).orElseGet(Quaternionf::new);
    }

    public static Vector3f forward(Player player) {
        return orientation(player).transform(new Vector3f(0, 0, 1));
    }

    public static Vector3f up(Player player) {
        return orientation(player).transform(new Vector3f(0, 1, 0));
    }

    public static void release(Player player, boolean enabled) {
        state(player).ifPresent(suitState -> suitState.setReleasing(enabled));
    }

    public static boolean boosting(Player player){
        return state(player).map(SpaceSuitMovementCapability::isBoosting).orElse(false);
    }

    public static boolean stabilizing(Player player) {
        return state(player).map(SpaceSuitMovementCapability::isStabilizing).orElse(false);
    }
}
