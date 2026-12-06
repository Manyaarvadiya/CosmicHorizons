package net.distant.cosmos.core.weather;

import net.distant.cosmos.api.universe.Cosmos;
import net.distant.cosmos.api.universe.data.Body;
import net.distant.cosmos.api.universe.data.weather.Meteor;
import net.distant.cosmos.core.entity.weather.meteor.FallingMeteorEntity;
import net.distant.cosmos.core.entity.weather.meteor.MeteorShardEntity;
import net.distant.cosmos.core.network.CosmosNetworkHandler;
import net.distant.cosmos.core.network.weather.meteor.MeteorDespawnPacket;
import net.distant.cosmos.core.registry.CosmosEntities;
import net.distant.cosmos.core.weather.meteor.MeteorType;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.network.PacketDistributor;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;

// rolls for meteor events per dimension and runs the launch jobs
@Mod.EventBusSubscriber
public final class CosmosWeatherManager {

    // GOLDEN_ANGLE spreads the meteors out around the anchor so they dont stack up
    private static final int IDLE_RECHECK = 200;
    private static final double APPROACH = 420.0; // how far away from the anchor the meteors start
    private static final double GOLDEN_ANGLE = Math.PI * (3.0 - Math.sqrt(5.0));
    private static final int MAX_AIRBORNE = 40;
    private static final int LAUNCHES_PER_TICK = 2;

    private static final List<Job> JOBS = new ArrayList<>();
    private static final Map<ResourceKey<Level>, Long> NEXT_ROLL = new HashMap<>(); // game time of the next roll per dimension
    private static final List<FallingMeteorEntity> AIRBORNE = new ArrayList<>();
    private static int launchBudget; // launches left in this tick

    private CosmosWeatherManager(){}

    public static void start(ServerLevel serverLevel, BlockPos anchor, CosmosWeatherType type) {
        Meteor meteor = meteor(serverLevel);
        JOBS.add(new Job(serverLevel, anchor, type, meteor != null ? meteor : new Meteor()));
    }

    @SubscribeEvent
    public static void onLevelTick(TickEvent.LevelTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.level instanceof ServerLevel level)) return;
        roll(level);

        // the meteors are not in the level, so nothing ticks them but this
        for(FallingMeteorEntity flying : AIRBORNE) if (flying.level() == level) flying.fly(level);
        AIRBORNE.removeIf(Entity::isRemoved);
        launchBudget = LAUNCHES_PER_TICK;
        JOBS.removeIf(job -> job.managedLevel == level && job.tick());
    }

    // fast /cosmos weather clear - drops the queued launches and everything already in the air
    public static int clear(ServerLevel serverLevel) {
        int cleared = 0;

        for (Iterator<Job> jobIterator = JOBS.iterator(); jobIterator.hasNext();) {
            if (jobIterator.next().managedLevel != serverLevel) continue;
            jobIterator.remove();
            cleared++;
        }

        for (Iterator<FallingMeteorEntity> jobIterator = AIRBORNE.iterator(); jobIterator.hasNext();) {
            FallingMeteorEntity meteor = jobIterator.next();
            if (meteor.level() != serverLevel) continue;
            meteor.discard();
            jobIterator.remove();
            cleared++;
        }
        for(MeteorShardEntity shard : serverLevel.getEntities(CosmosEntities.METEOR_SHARD.get(), entity -> true)) shard.discard();
        return cleared;
    }

    // the meteors are never tracked like normal entities so someone arriving mid flight has to be told by hand
    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) announce(player);
    }

    @SubscribeEvent
    public static void onRespawn(PlayerEvent.PlayerRespawnEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) announce(player);
    }

    @SubscribeEvent
    public static void onDimension(PlayerEvent.PlayerChangedDimensionEvent event){
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        // the despawn packets only go to the dimension the meteor is in, so whoever left would keep it forever
        for (FallingMeteorEntity meteor : AIRBORNE) {
            if (meteor.level().dimension() == event.getFrom()) CosmosNetworkHandler.INSTANCE.send(PacketDistributor.PLAYER.with(() -> player), new MeteorDespawnPacket(meteor.getId()));
        }
        announce(player);
    }

    @SubscribeEvent
    public static void onServerStopped(ServerStoppedEvent event) {
        // singleplayer keeps the jvm (and these statics) alive between worlds
        JOBS.clear();
        NEXT_ROLL.clear();
        AIRBORNE.clear();
    }

    private static void announce(ServerPlayer player){
        for (FallingMeteorEntity meteor : AIRBORNE) if (meteor.level() == player.level()) meteor.announceTo(player);
    }

    private static void roll(ServerLevel serverLevel) {
        long time = serverLevel.getGameTime();
        ResourceKey<Level> dimensionKey = serverLevel.dimension();
        Long due = NEXT_ROLL.get(dimensionKey);
        if (due != null && time < due) return;

        Meteor meteor = meteor(serverLevel);
        boolean active = meteor != null && meteor.timer > 0;
        NEXT_ROLL.put(dimensionKey, time + (active ? meteor.timer : IDLE_RECHECK));
        // same as the storm manager, first time only sets the timer
        if (due == null || !active || serverLevel.players().isEmpty()) return;


        RandomSource random = serverLevel.getRandom();
        ServerPlayer player = serverLevel.players().get(random.nextInt(serverLevel.players().size()));
        if (random.nextFloat() < meteor.shower) start(serverLevel, player.blockPosition(), CosmosWeatherType.METEOR_SHOWER);
        if (random.nextFloat() < meteor.crash) start(serverLevel, player.blockPosition(), CosmosWeatherType.METEOR_CRASH);
    }

    private static Meteor meteor(ServerLevel serverLevel){
        Body body = Cosmos.findBodyByDimension(serverLevel.dimension().location().toString());
        return body != null && body.hasSky() && body.sky.hasWeather() ? body.sky.weather.meteor : null;
    }

    // one meteor waiting for its tick to launch
    private record Launch(int tick, Vec3 origin, Vec3 heading, MeteorType type) {}

    // a single shower or crash - plans every meteor when created and launches them over time
    private static final class Job {

        private final ServerLevel managedLevel;
        private final BlockPos anchor;
        private final CosmosWeatherType type;
        private final boolean atmosphere;
        private final RandomSource random;
        private final List<Launch> queue = new ArrayList<>();

        private int ticks;

        Job(ServerLevel serverLevel, BlockPos anchor, CosmosWeatherType type, Meteor meteor) {
            this.managedLevel = serverLevel;
            this.anchor = anchor;
            this.type = type;
            this.atmosphere = meteor.atmosphere;
            this.random = serverLevel.getRandom();
            double azimuth = random.nextDouble()*Math.PI * 2.0;
            double rise = Math.tan(Math.toRadians(Mth.lerp(random.nextDouble(), 24.0, 34.0))) * APPROACH;
            Vec3 source = new Vec3(
                    anchor.getX() - Math.cos(azimuth) * APPROACH,
                    Math.min(anchor.getY() + rise, serverLevel.getMaxBuildHeight() - 16),
                    anchor.getZ() - Math.sin(azimuth) * APPROACH);

            // first the bunches and then the randoms - total is both
            int bunches = Math.max(0, meteor.bunches);
            int totalCount = bunches + Math.max(0, meteor.randoms);
            List<Vec3> slots = new ArrayList<>();
            for(int i = 0; i < totalCount; i++) slots.add(slot(i, totalCount));
            // RandomSource has no shuffle so it gets wrapped in a java Random
            Collections.shuffle(slots, new java.util.Random(random.nextLong()));

            // now launches are spread over the first 85% of the dration
            // i think im planning too much
            int window = (int) (type.duration() * 0.85);
            for (int i = 0; i < totalCount; i++) {

                int start = (int) ((i + random.nextDouble()) / totalCount*window);
                if (i < bunches) addBunch(slots.get(i), source, start, Math.max(1, meteor.bunchSize));
                else addRandom(slots.get(i), source, start);
            }
        }


        boolean tick() {
            int room = MAX_AIRBORNE;
            for (FallingMeteorEntity flying : AIRBORNE) if (flying.level() == managedLevel) room--;

            Iterator<Launch> launchIterator=queue.iterator();
            while (launchIterator.hasNext() && launchBudget > 0 && room > 0) {
                Launch launch = launchIterator.next();
                if (launch.tick > ticks) continue;
                FallingMeteorEntity meteor = FallingMeteorEntity.create(managedLevel, launch.origin, launch.heading, launch.type, atmosphere);
                AIRBORNE.add(meteor);
                launchIterator.remove();
                launchBudget--;
                room--;
            }

            ticks++;
            return queue.isEmpty();
        }

        // a bunch is a cluster of meteors aimed around one spot
        private void addBunch(Vec3 center, Vec3 source, int start, int size) {
            int material = random.nextInt(MeteorType.materials());
            int lead = type.rollTier(random.nextFloat());
            Vec3 cluster = source.add(scatter(30.0));
            int delay = start;

            for (int i = 0; i < size; i++) {
                int tier = i == 0 ? lead : Math.max(1, lead - random.nextInt(2));
                double angle = i*GOLDEN_ANGLE;
                double offset = 4.0 + Math.sqrt((i + 0.5) / size) * 16.0;
                Vec3 target = center.add(Math.cos(angle) * offset, 0.0, Math.sin(angle) * offset);
                Vec3 origin = cluster.add(scatter(6.0));
                queue.add(new Launch(delay, origin, target.subtract(origin).normalize(), MeteorType.of(material, tier)));
                delay += 2 + random.nextInt(4);
            }
        }

        // a random is a single meteor aimed at its own spot
        private void addRandom(Vec3 target, Vec3 source, int start) {
            MeteorType asteroid = MeteorType.of(random.nextInt(MeteorType.materials()),type.rollTier(random.nextFloat()));
            Vec3 origin = source.add(scatter(45.0));
            queue.add(new Launch(start, origin, target.subtract(origin).normalize(), asteroid));
        }
        // sunflower spiral, the sqrt keeps the spots even over the ring
        private Vec3 slot(int launchIndex, int launchTotal) {
            double angle = launchIndex*GOLDEN_ANGLE;
            double distance = type.inner() + Math.sqrt((launchIndex + 0.5) / launchTotal) * (type.outer() - type.inner());
            return new Vec3(anchor.getX() + Math.cos(angle) * distance, anchor.getY(), anchor.getZ()+Math.sin(angle) * distance);
        }

        private Vec3 scatter(double amount) {
            return new Vec3(jitter(amount), jitter(amount * 0.5), jitter(amount));
        }

        private double jitter(double amount) {
            return (random.nextDouble() - 0.5) * 2.0 * amount;
        }
    }
}
