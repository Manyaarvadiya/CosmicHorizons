package net.distant.cosmos.api.ship;

import net.distant.cosmos.core.entity.ship.Spaceship;
import net.distant.cosmos.core.suit.SpaceSuitMovement;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;

import java.util.function.Function;

// what the steel ship item does when you right click, pulled out so an addon ship item can call it with its own constructor
// server side only, the item decides about the stack and the client swing
public final class ShipLauncher {

    // feel based numbers, it should just slide out of your hands, nothing like the grenade throw
    private static final double NUDGE_POWER=0.3;
    private static final double NUDGE_LIFT = 0.12;

    private ShipLauncher() {
    }

    // landed or not is not decided here, Spaceship.onAddedToWorld puts it into the standing pose when the dimension isnt space
    // todo spawn point can end up inside a wall
    public static <S extends Spaceship> S launch(Level currentLevel, Player player, Function<Level, S> shipFactory, double spawnDistance) {
        Vec3 look = player.getLookAngle();
        Vec3 flat = new Vec3(look.x, 0.0, look.z);

        // looking straight up or down has no flat direction, then the body yaw has to do
        if (flat.lengthSqr() < 1.0E-4) flat = Vec3.directionFromRotation(0.0F, player.getYRot());

        flat = flat.normalize();

        S ship = shipFactory.apply(currentLevel);
        ship.moveTo(player.getX() + flat.x * spawnDistance, player.getY() + 0.1, player.getZ() + flat.z*spawnDistance, player.getYRot(), 0.0F);
        faceHeading(ship, flat);

        // nothing to lift against in space, it just drifts and the idle drag stops it
        double lift = SpaceSuitMovement.isInSpace(currentLevel) ? 0.0 : NUDGE_LIFT;
        ship.setDeltaMovement(flat.x * NUDGE_POWER, lift, flat.z * NUDGE_POWER);
        currentLevel.addFreshEntity(ship);

        currentLevel.playSound(null, player.blockPosition(), SoundEvents.ANVIL_PLACE, SoundSource.PLAYERS, 0.35F, 0.7F);
        return ship;
    }

    // the ship nose is -z in model space, so rotating around y by pi - yaw puts it on the heading. yaw = atan2(-x, z) is the vanilla look yaw in radians (worked it out on paper twice, test it ingame)
    private static void faceHeading(Spaceship spaceship, Vec3 flat) {
        float yaw = (float) Math.atan2(-flat.x, flat.z);
        Quaternionf facing = new Quaternionf().rotationY((float) Math.PI - yaw);

        spaceship.setRotations(facing);
        spaceship.setRotationsO(new Quaternionf(facing));
    }
}
