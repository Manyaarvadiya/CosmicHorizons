package net.distant.cosmos.core.client.render.ship;

import net.distant.cosmos.core.entity.ship.Spaceship;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public final class ShipReentry {

    public static final Frame NONE = new Frame(0.0F, new Vector3f(0.0F, 0.0F, -1.0F), 0.0F, 0.0F);
    // under this the renderer skips the reentry shaders completely
    public static final float VISIBLE = 0.02F;

    private static final float HEAT_RISE = 0.2F;
    private static final float HEAT_FALL = 0.18F;
    private static final float TURN_FOLLOW = 0.3F;
    private static final float MIN_LENGTH_SQR = 1.0E-6F;
    private static final long KEEP_TICKS = 1200L;
    private static final int MAX_STATES = 32;
    private static final long CLOCK_WRAP = 24000L;

    // keyed by uuid on purpose, the ship entity is a new object after a dimension handoff but keeps its uuid so the glow doesnt restart
    private static final Map<UUID, CookedState> STATES = new HashMap<>();

    // clock is seconds for the shader noise, wrapped so the float keeps its precision
    // look is 0 in space and 1 in a planet dimension, only the hull shader uses it
    public record Frame(float heat, Vector3f direction, float clock, float look) {
    }

    private ShipReentry() {
    }

    public static Frame frame(Spaceship spaceship, float partialTick){
        CookedState shipCooking = STATES.computeIfAbsent(spaceship.getUUID(), unseenShipUuid -> new CookedState());
        if(STATES.size() > MAX_STATES) {
            long time = spaceship.level().getGameTime();
            STATES.values().removeIf(other -> other != shipCooking && time - other.tick > KEEP_TICKS);
        }

        return shipCooking.frame(spaceship, partialTick);
    }

    public static void clear() {
        STATES.clear();
    }

    // the pilots client ship moves by deltaMovement and the position delta can lag a tick behind it, other ships only have the position
    private static Vec3 velocityOf(Spaceship spaceship){
        Vec3 moved = new Vec3(spaceship.getX() - spaceship.xo, spaceship.getY() - spaceship.yo, spaceship.getZ() - spaceship.zo);

        if (spaceship.isControlledByLocalInstance()) {
            Vec3 motion = spaceship.getDeltaMovement();

            if (motion.lengthSqr() > moved.lengthSqr()) return motion;
        }

        return moved;
    }

    // lerp + normalize shrinks to nothing when the heading flips (going up after down) and then snaps round 180. this rotates along the arc instead, learnt the slerp bit from the joml docs
    private static void turnToward(Vector3f fromDirection, Vector3f toDirection, float follow){
        float cos = Mth.clamp(fromDirection.dot(toDirection), -1.0F, 1.0F);
        if (cos > 0.99999F) {
            fromDirection.set(toDirection);
            return;
        }
        Vector3f axis = fromDirection.cross(toDirection, new Vector3f());

        // dead opposite has no axis, any perpendicular one will do
        if(axis.lengthSquared() < MIN_LENGTH_SQR) {
            axis = fromDirection.cross(Math.abs(fromDirection.y) < 0.9F ? new Vector3f(0.0F, 1.0F, 0.0F) : new Vector3f(1.0F, 0.0F, 0.0F), new Vector3f());
        }

        axis.normalize();
        fromDirection.rotateAxis((float) Math.acos(cos) * follow, axis.x, axis.y, axis.z).normalize();
    }

    private static final class CookedState {

        private boolean started;
        private long tick;
        private float previousHeat;
        private float currentHeat;
        private float previousLook;
        private float currentLook;
        private final Vector3f previousDir = new Vector3f(0.0F, 0.0F, -1.0F);
        private final Vector3f currentDir = new Vector3f(0.0F, 0.0F, -1.0F);

        Frame frame(Spaceship spaceship, float partialTick) {
            long time = spaceship.level().getGameTime();

            if(!started){
                started = true;
                tick = time;
                // starts on the real value, from 0 it would flash space lighting on the first frame
                previousLook = currentLook = HowMuchShouldTheShipBurn.planetLook(spaceship);
            } else if(time != tick) {
                tick = time;
                advance(spaceship);
            }

            Vector3f direction = new Vector3f(previousDir).lerp(currentDir, partialTick);

            // lerp between two opposite dirs gives zero, then just take the current one
            if(direction.lengthSquared() < MIN_LENGTH_SQR) {
                direction.set(currentDir);
            } else {
                direction.normalize();
            }

            return new Frame(Mth.lerp(partialTick, previousHeat, currentHeat), direction, ((time % CLOCK_WRAP) + partialTick) / 20.0F, Mth.lerp(partialTick, previousLook, currentLook));
        }

        private void advance(Spaceship spaceship) {
            Vec3 move = velocityOf(spaceship);
            double speedSquared = move.lengthSqr();
            HowMuchShouldTheShipBurn.AirUpThere air = HowMuchShouldTheShipBurn.airOf(spaceship);
            float target = HowMuchShouldTheShipBurn.targetOf(air, (float) Math.sqrt(speedSquared));

            previousLook = currentLook;
            currentLook = HowMuchShouldTheShipBurn.planetLook(spaceship);

            previousHeat = currentHeat;
            // under 300 blocks nothing burns, no easing out here or the glow would hang on below the line
            if (air != null && air.depth() * air.escape() <= HowMuchShouldTheShipBurn.LOW_ZERO_BLOCKS){
                previousHeat = 0.0F;
                currentHeat = 0.0F;
            } else {
                currentHeat += (target - currentHeat) * (target > currentHeat ? HEAT_RISE : HEAT_FALL);
            }
            previousDir.set(currentDir);

            // too slow to have a heading, keeps the old one so the flames dont snap around
            if (speedSquared < MIN_LENGTH_SQR) return;

            Vector3f nose = new Vector3f((float) move.x, (float) move.y, (float) move.z).normalize();

            turnToward(currentDir, nose, TURN_FOLLOW);
        }
    }
}
