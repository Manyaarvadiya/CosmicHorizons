package net.distant.cosmos.core.client.camera;

import net.distant.cosmos.core.entity.ship.Spaceship;
import net.distant.cosmos.core.ship.SpaceshipRider;
import net.distant.cosmos.core.ship.transfer.ShipHandoff;
import net.distant.cosmos.core.suit.SpaceSuitGeometry;
import net.distant.cosmos.core.suit.SpaceSuitMovement;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;

import javax.annotation.Nullable;
import java.util.UUID;


public final class CameraFrame {

    private static final float POLE_LIMIT = 0.99999F;
    private static boolean holding;
    static final int KIND_NONE = 0;
    static final int KIND_SUIT = 1;
    static final int KIND_SHIP=2;

    public record Angles(float yaw, float pitch, float roll) {
    }

    private CameraFrame() {
    }

    @Nullable
    public static Quaternionf viewRotation(Player player, float partialTick, boolean mirrored){
        Quaternionf target = null;
        int kind = KIND_NONE;
        Quaternionf held = player.getVehicle() == null ? ShipHandoff.heldView() : null;

        if (holding && held == null) {
            CameraBlend.bridge();
        }

        holding=held != null;

        if (held != null) {
            target = mirrored ? held.rotateY(Mth.PI) : held;
            kind = KIND_SHIP;
        } else if (SpaceSuitMovement.isViewActive(player)){
            target = SpaceSuitGeometry.getViewRotation(player, partialTick, mirrored);
            kind = KIND_SUIT;
        } else {
            Spaceship ship=SpaceshipRider.shipOf(player);

            if (ship != null) {
                target = SpaceshipRider.viewRotation(player, ShipCameraLag.rotation(ship, partialTick), partialTick, mirrored);
                kind = KIND_SHIP;

                ShipHandoff.rememberView(mirrored ? new Quaternionf(target).rotateY(Mth.PI) : target);
            }
        }

        if (target == null) {
            Quaternionf vanilla = vanillaRotation(player, partialTick, mirrored);
            Quaternionf blended = CameraBlend.rotation(kind, vanilla, mirrored, true);
            return blended == null ? null : blended.rotateY(Mth.PI);
        }

        Quaternionf camera = new Quaternionf(target).rotateY(Mth.PI);
        return CameraBlend.rotation(kind, camera, mirrored, false).rotateY(Mth.PI);
    }

    public static int kindOf(Player player) {
        if (player.getVehicle() == null && ShipHandoff.isHolding()) {
            return KIND_SHIP;
        }

        if (SpaceSuitMovement.isViewActive(player)) {
            return KIND_SUIT;
        }

        return SpaceshipRider.shipOf(player) != null ? KIND_SHIP : KIND_NONE;
    }

    @Nullable
    public static Vec3 heldPosition(Player player, float partialTick){
        Vec3 offset = player.getVehicle() == null ? ShipHandoff.heldOffset() : null;

        if (offset == null) {
            return null;
        }

        Vec3 anchor = player.getPosition(partialTick);
        UUID carriedShipUuid = ShipHandoff.carriedShip();

        if (carriedShipUuid != null && player.level() instanceof ClientLevel level) {
            for(Entity entity : level.entitiesForRendering()) {
                if(entity instanceof Spaceship ship && ship.getUUID().equals(carriedShipUuid)){
                    anchor = ship.getPosition(partialTick);
                    break;
                }
            }
        }

        Vec3 velocity = ShipHandoff.heldMotion();
        double ticks = ShipHandoff.gapTicks();

        if (velocity == null || ticks <= 0.0D) return anchor.add(offset);

        return anchor.add(offset).add(velocity.scale(ticks));
    }

    private static Quaternionf vanillaRotation(Player player, float partialTick, boolean mirrored) {
        float yaw = player.getViewYRot(partialTick);
        float pitch = player.getViewXRot(partialTick);

        if (mirrored){
            yaw += 180.0F;
            pitch=-pitch;
        }

        return new Quaternionf().rotationYXZ(-yaw * Mth.DEG_TO_RAD + Mth.PI, pitch * Mth.DEG_TO_RAD, 0.0F);
    }

    @Nullable
    public static Quaternionf billboardRotation(Player player, float partialTick, boolean mirrored) {
        Quaternionf viewMatrix = viewRotation(player, partialTick, mirrored);

        if (viewMatrix == null) {
            return null;
        }

        return viewMatrix.rotateY(Mth.PI);
    }

    public static Angles anglesOf(Quaternionf rotation) {
        float m00 = 1.0F - 2.0F * (rotation.y * rotation.y + rotation.z * rotation.z);
        float m01 = 2.0F * (rotation.x * rotation.y - rotation.z * rotation.w);
        float m02 = 2.0F * (rotation.x * rotation.z + rotation.y * rotation.w);
        float m10 = 2.0F * (rotation.x * rotation.y + rotation.z * rotation.w);
        float m11 = 1.0F - 2.0F * (rotation.x * rotation.x + rotation.z * rotation.z);
        float m12 = 2.0F*(rotation.y * rotation.z-rotation.x * rotation.w);
        float m22 = 1.0F - 2.0F * (rotation.x * rotation.x + rotation.y * rotation.y);

        float pitch = (float) Math.asin(Mth.clamp(-m12, -1.0F, 1.0F));
        float yaw;
        float roll;

        if (Math.abs(m12) > POLE_LIMIT) {
            yaw = (float) Math.atan2(m12 < 0.0F ? m01 : -m01, m00);
            roll = 0.0F;
        } else {
            yaw = (float) Math.atan2(m02, m22);
            roll = (float) Math.atan2(m10, m11);
        }

        return new Angles(
                -yaw * Mth.RAD_TO_DEG - 180.0F,
                -pitch * Mth.RAD_TO_DEG,
                -roll * Mth.RAD_TO_DEG
        );
    }
}
