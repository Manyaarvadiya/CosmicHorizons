package net.distant.cosmos.core.ship;

import net.distant.cosmos.core.entity.ship.Spaceship;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import javax.annotation.Nullable;

public final class SpaceshipRider {

    private SpaceshipRider(){
    }

    @Nullable
    public static Spaceship shipOf(Entity entity) {
        // only counts as riding for the flight stuff when the ship is in flight mode
        if(entity.getVehicle() instanceof Spaceship ship && ship.isFlightMode()) {
            return ship;
        }
        return null;
    }

    public static Quaternionf bodyRotation(Spaceship spaceship, float partialTick) {
        // flip by PI, same as syncRider in Spaceship
        return spaceship.getRotations(partialTick).rotateY(Mth.PI).normalize();
    }
    public static Quaternionf viewRotation(Player player,Spaceship spaceship, float partialTick, boolean mirrored) {
        return viewRotation(player,spaceship.getRotations(partialTick), partialTick, mirrored);
    }

    public static Quaternionf viewRotation(Player player, Quaternionf shipRotation, float partialTick, boolean mirrored) {
        // same chain as SpaceSuitGeometry.getViewRotation but starting from the ship rot
        Quaternionf rotation = new Quaternionf(shipRotation)
                .rotateY(Mth.PI)
                .rotateY(Mth.PI - player.getViewYRot(partialTick)*Mth.DEG_TO_RAD)
                .rotateX(-player.getViewXRot(partialTick) * Mth.DEG_TO_RAD)
                .normalize();

        return mirrored ? rotation.rotateY(Mth.PI) : rotation;
    }

    public static Vec3 eyeOffset(Player player, Spaceship spaceship, float partialTick) {
        float eyeHeight = player.getEyeHeight();
        // rotate the eye, then subtract the normal eye height so only the offset from the rotation is left
        Vector3f eye = new Vector3f(0.0F, eyeHeight, 0.0F).rotate(bodyRotation(spaceship, partialTick));
        return new Vec3(eye.x, eye.y - eyeHeight, eye.z);
    }
}
