package net.distant.cosmos.core.client.weather.meteor;

import net.distant.cosmos.core.entity.weather.meteor.FallingMeteorEntity;
import net.distant.cosmos.core.weather.meteor.MeteorType;
import net.distant.cosmos.core.network.weather.meteor.MeteorPositionPacket;
import net.distant.cosmos.core.network.weather.meteor.MeteorSpawnPacket;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

import java.util.Collection;
import java.util.Collections;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@OnlyIn(Dist.CLIENT)
// client copy of the meteors in the sky, kept from the packets
public final class MeteorEntityRegistry {

    static final int SEA_LEVEL = 63;
    private static final int RESYNC_THRESHOLD = 2; // steps off before the client resyncs
    private static final double NUDGE = 0.1;

    private static final Map<Integer, MeteorRenderData> REGISTRY = new ConcurrentHashMap<>();

    private static long ticks;

    private MeteorEntityRegistry() {}

    // if the meteor is already known the spawn packet just resyncs its clock
    public static void onSpawnPacket(MeteorSpawnPacket spawnPacket) {
        if (spawnPacket.typeOrdinal < 0 || spawnPacket.typeOrdinal >= MeteorType.values().length) return;
        MeteorRenderData existing = REGISTRY.get(spawnPacket.entityId);
        if (existing != null) {
            existing.reset(spawnPacket.ticksSinceSpawn, clientTime());
            return;
        }
        REGISTRY.put(spawnPacket.entityId, new MeteorRenderData(spawnPacket, clientTime()));
    }
    // position packet only snaps the clock when its more than 2 steps off, small errors get nudged out. the client shows the meteor a step behind, a repeated step means the server is waiting
    public static void onPositionPacket(MeteorPositionPacket positionPacket) {
        MeteorRenderData meteorData = REGISTRY.get(positionPacket.entityId);
        if (meteorData == null) return;
        meteorData.receive(positionPacket.gameTime, clientTime());
    }

    public static void onDespawnPacket(int entityId) {
        REGISTRY.remove(entityId);
    }

    public static Collection<MeteorRenderData> activeMeteors() {
        return Collections.unmodifiableCollection(REGISTRY.values());
    }

    public static void clear() {
        REGISTRY.clear();
    }


    // own tick counter, the level game time gets set from the server time packets and jumps around
    static long clientTime() {
        return ticks;
    }

    static void tick() {
        ticks++;
    }

    @OnlyIn(Dist.CLIENT)
    public static final class MeteorRenderData {

        public final int entityId;
        public final double spawnX, spawnY, spawnZ;
        public final float dirX, dirY, dirZ;
        public final float spawnYf;
        public final boolean atmosphere;
        public final MeteorType type;

        // volatile cuz packets come in on the netty thread and the renderer reads these
        private volatile double syncedSteps; // steps at the last sync
        private volatile long syncedTime; // client tick of the last sync
        private volatile long lastStep; // newest step the server told us
        private volatile boolean waiting; // the server sent the same step twice

        MeteorRenderData(MeteorSpawnPacket spawnPacket, long clientGameTime) {
            this.entityId = spawnPacket.entityId;
            this.spawnX = spawnPacket.spawnX;
            this.spawnY = spawnPacket.spawnY;
            this.spawnZ = spawnPacket.spawnZ;
            this.dirX  = spawnPacket.dirX;
            this.dirY = spawnPacket.dirY;
            this.dirZ = spawnPacket.dirZ;
            this.spawnYf = spawnPacket.spawnYf;
            this.atmosphere = spawnPacket.atmosphere;
            this.type = MeteorType.byOrdinal(spawnPacket.typeOrdinal);
            reset(spawnPacket.ticksSinceSpawn, clientGameTime);
        }
        void sync(double steps, long time) {
            syncedSteps = steps;
            syncedTime = time;
        }
        void reset(long stepCount, long clientGameTime){
            lastStep = stepCount;
            waiting = false;
            sync(stepCount, clientGameTime);
        }
        void receive(long serverStepCount, long clientGameTime) {
            boolean wasWaiting = waiting;
            waiting = serverStepCount <= lastStep;
            lastStep = Math.max(lastStep, serverStepCount);
            if (waiting) {
                sync(serverStepCount, clientGameTime);
                return;
            }
            double guess = guess(clientGameTime, 0f);
            double offset = serverStepCount - 1 - guess;
            if (wasWaiting || Math.abs(offset) > RESYNC_THRESHOLD) sync(serverStepCount - 1, clientGameTime);
            else sync(guess + offset*NUDGE, clientGameTime);
        }
        private double guess(long time, float partialTick) {
            return syncedSteps + (time - syncedTime) + partialTick;
        }
        // steps travelled right now, guessed from the last sync. runs one step behind the server, only stops when the server says it is waiting
        double steps(long time, float partialTick) {
            double steps = guess(time, partialTick);
            return waiting ? Math.min(steps, lastStep) : steps;
        }

        // steps -> distance along the flight path, FallingMeteorEntity does the actual curve, im just reusing it so both sides match
        public double[] position(long time, float partialTick) {
            double travelDist = FallingMeteorEntity.distance(Math.max(0.0, steps(time, partialTick)));
            return new double[]{spawnX + dirX * travelDist, spawnY + dirY * travelDist, spawnZ+dirZ * travelDist};
        }
        public float progress(double yValue) {
            return (float) FallingMeteorEntity.progress(spawnYf, yValue, SEA_LEVEL);
        }
    }
}
