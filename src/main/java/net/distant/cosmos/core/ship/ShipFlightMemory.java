package net.distant.cosmos.core.ship;

import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;

import javax.annotation.Nullable;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

// client side snapshots of the last flight state per ship, so getting back on right after a dimension switch picks up where it left off
public final class ShipFlightMemory {

    // 5 seconds worth of ticks
    private static final long MAX_AGE_TICKS = 100L;
    private static final int MAX_ENTRIES = 16;

    // should only be touched from the client thread.
    private static final Map<UUID, Snapshot> SNAPSHOTS = new HashMap<>();

    // everything needed to restore the feel of a flight on the client: velocity, orientation, throttle, reverse and super levels and the game time of the capture
    public record Snapshot(Vec3 velocity, Quaternionf rotation, float throttle, float reverse, float superLevel, long time) {
    }

    private ShipFlightMemory() {
    }

    public static void remember(UUID shipUuid,Vec3 velocity, Quaternionf rotation, float throttle, float reverse, float superLevel, long time) {
        if(SNAPSHOTS.size() >= MAX_ENTRIES && !SNAPSHOTS.containsKey(shipUuid)) {
            // only cleans up when its full and the ship is new, doing it every call is wastefull
            SNAPSHOTS.values().removeIf(rememberedFlight -> time - rememberedFlight.time() > MAX_AGE_TICKS);
        }

        SNAPSHOTS.put(shipUuid, new Snapshot(velocity, new Quaternionf(rotation), throttle, reverse, superLevel, time));
    }

    @Nullable
    public static Snapshot recall(UUID shipUuid, long time) {
        Snapshot rememberedFlight = SNAPSHOTS.get(shipUuid);

        if(rememberedFlight == null){
            return null;
        }

        long age = time - rememberedFlight.time();

        // negative age = game time went backwards, after a reload. drop it too
        if (age < 0L || age > MAX_AGE_TICKS){
            SNAPSHOTS.remove(shipUuid);
            return null;
        }

        return rememberedFlight;
    }

    @Nullable
    public static Snapshot latest(UUID shipUuid){
        // no age check on purpose, this is for after a handoff
        return SNAPSHOTS.get(shipUuid);
    }

    public static void forget(UUID shipUuid){
        SNAPSHOTS.remove(shipUuid);
    }

    public static void clear() {
        SNAPSHOTS.clear();
    }
}
