package net.distant.cosmos.core.entity.ship;


import net.distant.cosmos.core.suit.SpaceSuitGeometry;
import net.distant.cosmos.core.suit.SpaceSuitMovement;
import net.distant.cosmos.core.capability.suit.SpaceSuitMovementProvider;
import net.distant.cosmos.core.ship.transfer.ShipHandoff;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import javax.annotation.Nullable;

final class SpaceshipDismount {

    private SpaceshipDismount() {}

    static boolean isDisconnecting(Entity passenger) {
        return passenger instanceof ServerPlayer player
                && player.connection != null
                && !player.connection.connection.isConnected();
    }

    static void align(Level currentLevel, Entity passenger, Quaternionf seatedView, @Nullable Quaternionf lastView) {
        if (!(passenger instanceof Player player)) {
            return;
        }

        boolean space = SpaceSuitMovement.isInSpace(currentLevel);

        if (space && SpaceSuitMovement.isActive(player)) {
            alignSuitToShip(player, seatedView, lastView);
        } else {
            faceHeading(player, seatedView, lastView, space);
        }

        if (lastView != null) {
            ShipHandoff.holdDismountLook(player.getYRot(), player.getXRot());
        }
    }

    // lastView is the look quat from the seat, if its missing we fall back to the ship rot
    // pitch only survives in space, on the ground its flattened to 0
    private static void faceHeading(Player player, Quaternionf seatedView, @Nullable Quaternionf lastView, boolean space) {
        Vector3f forward = lastView != null
                ? new Vector3f(0.0F, 0.0F, 1.0F).rotate(lastView)
                : new Vector3f(0.0F, 0.0F, -1.0F).rotate(seatedView);

        if (forward.x * forward.x + forward.z * forward.z < 1.0E-6F){
            forward.set(0.0F, 0.0F, -1.0F).rotate(seatedView);
        }


        float exitYawDegrees = (float) Math.toDegrees(Math.atan2(-forward.x, forward.z));
        float exitPitchDegrees = space
                ? Mth.clamp((float) -Math.toDegrees(Math.asin(Mth.clamp(forward.y, -1.0F, 1.0F))), -90.0F, 90.0F)
                : 0.0F;

        player.setYRot(exitYawDegrees);
        player.yRotO = exitYawDegrees;
        player.setXRot(exitPitchDegrees);
        player.xRotO = exitPitchDegrees;
        player.yHeadRot = exitYawDegrees;
        player.yHeadRotO = exitYawDegrees;
        player.yBodyRot = exitYawDegrees;
        player.yBodyRotO = exitYawDegrees;
    }

    private static void alignSuitToShip(Player player, Quaternionf seatedView, @Nullable Quaternionf lastView){
        player.yRotO = player.getYRot();
        player.xRotO = player.getXRot();

        Quaternionf body = lastView != null
                ? lastView.mul(SpaceSuitGeometry.getLookFrame(player).invert()).normalize()
                : seatedView.rotateY(Mth.PI).normalize();


        player.getCapability(SpaceSuitMovementProvider.CAPABILITY).ifPresent(suitMovement -> {
            suitMovement.setProneAngle(0.0F);
            suitMovement.setSwimming(false);
            suitMovement.setReleasing(false);
            suitMovement.setBodyRotImmediate(body);
        });
    }
}
