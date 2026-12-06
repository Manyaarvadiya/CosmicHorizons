package net.distant.cosmos.core.ship.transfer;

import net.distant.cosmos.api.universe.Cosmos;
import net.distant.cosmos.api.universe.data.Body;
import net.distant.cosmos.api.universe.data.StarScape;
import net.distant.cosmos.api.universe.data.object.Planet;
import net.distant.cosmos.core.network.CosmosNetworkHandler;
import net.distant.cosmos.core.entity.ship.Spaceship;
import net.distant.cosmos.core.network.ship.ShipHandoffPacket;
import net.distant.cosmos.core.universe.PlanetEntry;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.protocol.game.ClientboundSetPassengersPacket;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.TicketType;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.portal.PortalInfo;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.util.ITeleporter;
import net.minecraftforge.network.PacketDistributor;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;

// server side handling of moving a player and their ship to another dimension. The queues below are drained from tick(), so the heavy steps
// (chunk loading, teleporting, boarding) are spread over separate ticks.
public final class ShipTransfer {

    // ticks to wait before putting the player back on the ship
    private static final int RIDE_DELAY = 1;
    // gives up boarding after this many ticks
    private static final int RIDE_LIMIT = 200;
    private static final int RIDE_RESEND = 12;
    private static final int PRELOAD_INTERVAL = 10;
    private static final int PRELOAD_RADIUS = 5;
    private static final int READY_RADIUS = 3;
    private static final int LANDING_LIMIT = 400;
    // cooldown so you cant get transferred twice in a row
    private static final int TRANSFER_COOLDOWN = 60;
    private static final double ESCAPE_PRELOAD_FROM =0.2D;
    private static final float NEAR_FACTOR = 2.5F;
    private static final int RETURN_RADIUS = 3;
    private static final int WALKER_LIMIT = 400;
    private static final TicketType<ChunkPos> ARRIVAL_TICKET =
            TicketType.create("cosmos_arrival", Comparator.comparingLong(ChunkPos::toLong), 200);
    private static final TicketType<ChunkPos> RETURN_TICKET =
            TicketType.create("cosmos_return", Comparator.comparingLong(ChunkPos::toLong), 1200);

    // pending = just moved, waiting for the player to sit down. landings = waiting for chunks, requests = run next tick, walkers = same as landings but no ship
    private static final List<Pending> PENDING = new ArrayList<>();
    private static final List<Landing> LANDINGS = new ArrayList<>();
    private static final List<Request> REQUESTS = new ArrayList<>();
    private static final List<Walker> WALKERS = new ArrayList<>();
    // recent transfers with thier cooldown ticks, isTransferring checks it too so the escape handler stays out of the way
    private static final Map<UUID, Integer> RECENT = new HashMap<>();


    private static final class Pending {

        private final UUID player;
        private final UUID ship;
        private final ResourceKey<Level> dimension;
        private int age;
        private int boarded=-1;
        private boolean resent;


        private Pending(UUID playerId,UUID ship, ResourceKey<Level> dimension) {
            this.player = playerId;
            this.ship = ship;
            this.dimension = dimension;
        }
    }

    private static final class Landing {

        private final UUID player;
        private final UUID ship;
        private final String dimensionId;
        private final int faceIndex;
        private int age;

        private Landing(UUID playerId, UUID ship, String dimensionId, int faceIndex){
            this.player = playerId;
            this.ship = ship;
            this.dimensionId = dimensionId;
            this.faceIndex = faceIndex;
        }
    }

    private static final class Request {

        private final UUID player;
        private final UUID ship;
        private final ResourceKey<Level> dimension;
        private final Vec3 position;
        private final Quaternionf align;
        private int age;

        private Request(UUID playerId, UUID ship, ResourceKey<Level> dimension, Vec3 position, @Nullable Quaternionf align) {
            this.player = playerId;
            this.ship=ship;
            this.dimension = dimension;
            this.position = position;
            this.align = align;
        }
    }

    private static final class Walker {

        private final UUID player;
        private final ResourceKey<Level> dimension;
        private final Vec3 position;
        private int age;
        private Walker(UUID playerId, ResourceKey<Level> dimension, Vec3 position){
            this.player=playerId;
            this.dimension = dimension;
            this.position = position;
        }
    }

    private ShipTransfer() {
    }

    // all the lists above are static so they outlive a singleplayer world, quitting mid landing left stale entries which blocked or replayed on the next join
    public static void forget(UUID playerId) {
        PENDING.removeIf(pending -> pending.player.equals(playerId));
        LANDINGS.removeIf(landing -> landing.player.equals(playerId));
        REQUESTS.removeIf(request -> request.player.equals(playerId));
        WALKERS.removeIf(walker -> walker.player.equals(playerId));
        RECENT.remove(playerId);
    }

    public static void clear() {
        PENDING.clear();
        LANDINGS.clear();
        REQUESTS.clear();
        WALKERS.clear();
        RECENT.clear();
    }

    // connection is already closed but the player object can still be in the list for a bit
    private static boolean leaving(ServerPlayer player) {
        return player.connection == null || !player.connection.connection.isConnected();
    }

    public static boolean isTransferring(ServerPlayer player){
        if (RECENT.containsKey(player.getUUID())) {
            return true;
        }

        for(Request request : REQUESTS) {
            if(request.player.equals(player.getUUID())) return true;
        }

        for (Walker walker : WALKERS){
            if(walker.player.equals(player.getUUID())) {
                return true;
            }
        }

        return false;
    }

    public static void queuePlayer(ServerPlayer player, ServerLevel target, Vec3 position) {
        for(Walker walker : WALKERS) {
            if (walker.player.equals(player.getUUID())) {
                return;
            }
        }

        WALKERS.add(new Walker(player.getUUID(), target.dimension(), position));
    }

    public static void sendPlayer(ServerPlayer player, ServerLevel target, Vec3 position) {
        ChunkPos chunk = new ChunkPos(BlockPos.containing(position));

        target.getChunkSource().addRegionTicket(ARRIVAL_TICKET, chunk, PRELOAD_RADIUS, chunk);
        RECENT.put(player.getUUID(), TRANSFER_COOLDOWN);
        CosmosNetworkHandler.INSTANCE.send(PacketDistributor.PLAYER.with(() -> player), new ShipHandoffPacket(true));
        player.teleportTo(target, position.x, position.y, position.z, player.getYRot(), player.getXRot());
        player.fallDistance = 0.0F;
    }

    private static void tickWalkers(MinecraftServer server) {
        Iterator<Walker> iterator = WALKERS.iterator();

        while (iterator.hasNext()){
            Walker walker = iterator.next();
            ServerPlayer player = server.getPlayerList().getPlayer(walker.player);
            ServerLevel target = server.getLevel(walker.dimension);

            if (++walker.age > WALKER_LIMIT || player == null || target == null || player.level() == target) {
                iterator.remove();
                continue;
            }

            if(!isReady(target, walker.position)){
                if(walker.age % PRELOAD_INTERVAL == 1) {
                    hold(target, walker.position);
                }

                continue;
            }

            iterator.remove();
            sendPlayer(player, target, walker.position);
        }
    }

    public static void queueLanding(ServerPlayer player, Spaceship ship, String dimensionId, int faceIndex) {
        for (Landing landing : LANDINGS) {
            if(landing.player.equals(player.getUUID())){
                landing.age = 0;
                return;
            }
        }

        LANDINGS.add(new Landing(player.getUUID(), ship.getUUID(), dimensionId, faceIndex));
    }

    private static boolean land(MinecraftServer server, Landing landing) {
        ServerPlayer player = server.getPlayerList().getPlayer(landing.player);

        if(player == null || leaving(player) || !(player.getControlledVehicle() instanceof Spaceship ship) || !ship.getUUID().equals(landing.ship)) {
            return true;
        }

        String curDimensionId = player.level().dimension().location().toString();
        StarScape starScape = Cosmos.findStarScapeByDimension(curDimensionId);
        if(starScape == null || !curDimensionId.equals(starScape.dimensionId)) {
            return true;
        }

        Planet target = PlanetEntry.findByDimension(starScape, landing.dimensionId);
        ServerLevel tgtLevel= levelOf(server, landing.dimensionId);
        if (target == null || tgtLevel == null || ship.getLandingLevel() <= 0.0F) {
            return true;
        }
        Vec3 arrival = ArrivalPoints.arrival(target, tgtLevel);

        if(!isReady(tgtLevel, arrival)){
            if(landing.age % PRELOAD_INTERVAL == 1){
                hold(tgtLevel, arrival);
            }

            return false;
        }

        transfer(player, ship, tgtLevel, arrival, ArrivalPoints.landingAlignment(target, ship.position(), landing.faceIndex));
        return true;
    }

    private static void tickLandings(MinecraftServer server) {
        Iterator<Landing> iterator = LANDINGS.iterator();

        while (iterator.hasNext()){
            Landing landing = iterator.next();
            if (++landing.age > LANDING_LIMIT || land(server, landing)){
                iterator.remove();
            }
        }
    }

    // needs the whole 7x7 square of chunks around the arrival point loaded
    public static boolean isReady(ServerLevel target, Vec3 position) {
        ChunkPos center=new ChunkPos(BlockPos.containing(position));

        for(int xValue = -READY_RADIUS; xValue <= READY_RADIUS; xValue++) {
            for(int zValue = -READY_RADIUS; zValue <= READY_RADIUS; zValue++) {
                if (!target.getChunkSource().hasChunk(center.x + xValue, center.z + zValue)){
                    return false;
                }
            }
        }

        return true;
    }

    // region ticket around the arrival point, isReady then waits until the chunks inside READY_RADIUS are really there
    public static void hold(ServerLevel target,Vec3 position){
        ChunkPos chunk = new ChunkPos(BlockPos.containing(position));
        target.getChunkSource().addRegionTicket(ARRIVAL_TICKET, chunk, PRELOAD_RADIUS, chunk);
    }

    // sky renderer (universe code) still calls these two through here
    public static Vector3f sunDirection(StarScape system, Body body) {
        return ArrivalPoints.sunDirection(system, body);
    }

    public static Quaternionf spaceAlignment(StarScape system, Body body) {
        return ArrivalPoints.spaceAlignment(system, body);
    }

    public static void preload(ServerPlayer player) {
        // only every few ticks, the tickets dont need more
        if (player.tickCount % PRELOAD_INTERVAL != 0){
            return;
        }

        boolean riding = player.getVehicle() instanceof Spaceship;
        Entity subject = riding ? player.getVehicle() : player;
        String dimensionId = player.level().dimension().location().toString();
        StarScape starScape = Cosmos.findStarScapeByDimension(dimensionId);

        if (starScape == null){
            return;
        }


        if (dimensionId.equals(starScape.dimensionId)) {
            preloadPlanet(player,subject, starScape);
        }else{
            preloadSpace(player, subject, riding, starScape, dimensionId);
        }
    }

    private static void preloadPlanet(ServerPlayer player, Entity subject, StarScape starScape) {
        Planet planet = PlanetEntry.findNear(starScape, subject.position().toVector3f(), NEAR_FACTOR);
        ServerLevel target = planet == null ? null : levelOf(player.getServer(),planet.dimensionId);

        if(target == null) {
            return;
        }

        ChunkPos chunk = new ChunkPos(BlockPos.containing(ArrivalPoints.arrival(planet, target)));
        target.getChunkSource().addRegionTicket(ARRIVAL_TICKET, chunk, PRELOAD_RADIUS, chunk);
    }

    private static void preloadSpace(ServerPlayer player, Entity subject, boolean riding, StarScape starScape, String dimensionId) {
        Body body = Cosmos.findBodyByDimension(dimensionId);
        if (body == null || body.dimensionEscapeRadius <= 0.0F || subject.getY() < body.dimensionEscapeRadius * ESCAPE_PRELOAD_FROM) {
            return;
        }

        ServerLevel target = levelOf(player.getServer(), starScape.dimensionId);


        if(target == null) {
            return;
        }

        Vec3 arrival = riding ? ArrivalPoints.spaceArrival(starScape, body) : ArrivalPoints.spaceExit(starScape,body);
        ChunkPos chunk = new ChunkPos(BlockPos.containing(arrival));
        target.getChunkSource().addRegionTicket(ARRIVAL_TICKET, chunk, PRELOAD_RADIUS, chunk);
    }

    @Nullable
    public static ServerLevel levelOf(@Nullable MinecraftServer server, String dimensionId) {
        ResourceLocation location = ResourceLocation.tryParse(dimensionId);

        if(server == null || location == null) {
            return null;
        }

        return server.getLevel(ResourceKey.create(Registries.DIMENSION, location));
    }

    public static boolean transfer(ServerPlayer player, Spaceship ship, ServerLevel target, Vec3 position) {
        return transfer(player, ship, target, position, null);
    }
    public static boolean transfer(ServerPlayer player,Spaceship ship, ServerLevel target, Vec3 position, @Nullable Quaternionf align){
        if (isTransferring(player)) return false;
        REQUESTS.add(new Request(player.getUUID(), ship.getUUID(), target.dimension(), position, align));
        return true;
    }

    private static void tickRequests(MinecraftServer server) {
        if(REQUESTS.isEmpty()) {
            return;
        }

        List<Request> dueRequests =new ArrayList<>(REQUESTS);
        List<Request> retryNextTick = new ArrayList<>();
        REQUESTS.clear();

        for (Request request : dueRequests) {
            ServerPlayer player = server.getPlayerList().getPlayer(request.player);
            ServerLevel target = server.getLevel(request.dimension);


            if (player == null || target == null || leaving(player) || !(player.getControlledVehicle() instanceof Spaceship ship) || !ship.getUUID().equals(request.ship)){
                continue;
            }

            if (player.level() == target) {
                continue;
            }

            if (!isReady(target, request.position)) {
                hold(target, request.position);
                // used to just drop it here and the ship sat in space waiting
                if (++request.age < LANDING_LIMIT) retryNextTick.add(request);
                continue;
            }

            RECENT.put(request.player, TRANSFER_COOLDOWN);
            execute(player, ship, target, request.position, request.align);
        }

        REQUESTS.addAll(retryNextTick);
    }

    private static void tickRecent() {
        Iterator<Map.Entry<UUID, Integer>> iterator = RECENT.entrySet().iterator();


        while (iterator.hasNext()){
            Map.Entry<UUID, Integer> entry = iterator.next();

            if(entry.getValue() <= 1) {
                iterator.remove();
            }else {
                entry.setValue(entry.getValue() - 1);
            }
        }
    }

    private static boolean execute(ServerPlayer player, Spaceship ship,ServerLevel target, Vec3 position, @Nullable Quaternionf align) {
        ChunkPos chunk = new ChunkPos(BlockPos.containing(position));

        target.getChunkSource().addRegionTicket(ARRIVAL_TICKET, chunk, PRELOAD_RADIUS, chunk);

        if (ship.level() instanceof ServerLevel origin) {
            ChunkPos home = new ChunkPos(ship.blockPosition());
            origin.getChunkSource().addRegionTicket(RETURN_TICKET, home, RETURN_RADIUS, home);
        }
        ship.markLanded();
        ship.beginHandoff();
        CosmosNetworkHandler.INSTANCE.send(PacketDistributor.PLAYER.with(() -> player), new ShipHandoffPacket(ship.getUUID(), align));
        player.stopRiding();

        // order matters here, ship first and then the player and then boarding again, player first desynced
        Entity moved = ship.changeDimension(target, new Placement(position));

        if(!(moved instanceof Spaceship movedShip)) {
            ship.endHandoff();
            return false;
        }
        if(align != null){
            movedShip.carryAcross(align);
        }
        movedShip.markLanded();
        player.teleportTo(target, position.x, position.y, position.z, player.getYRot(), player.getXRot());
        player.fallDistance = 0.0F;


        Pending pending = new Pending(player.getUUID(), movedShip.getUUID(), target.dimension());

        PENDING.add(pending);
        board(player, movedShip, pending);
        return true;
    }

    private static void board(ServerPlayer player, Spaceship ship, Pending pending){
        // so the chunk tracking knows the player moved before the seat packet
        player.serverLevel().getChunkSource().move(player);

        if(player.startRiding(ship, true)) pending.boarded = 0;
    }

    // advances every queue once per server tick. Pending boardings wait RIDE_DELAY ticks, are dropped after RIDE_LIMIT and are removed once the ship has a pilot
    public static void tick(MinecraftServer server) {
        tickLandings(server);
        tickRequests(server);
        tickWalkers(server);
        tickRecent();

        if(PENDING.isEmpty()) {
            return;
        }

        Iterator<Pending> iterator = PENDING.iterator();

        while(iterator.hasNext()) {
            Pending pending = iterator.next();
            pending.age++;

            if(pending.age < RIDE_DELAY) {
                continue;
            }

            ServerPlayer player = server.getPlayerList().getPlayer(pending.player);

            if(player == null || pending.age > RIDE_LIMIT) {
                iterator.remove();
                continue;
            }


            if (player.level().dimension() != pending.dimension) {
                continue;
            }

            if (!(player.serverLevel().getEntity(pending.ship) instanceof Spaceship ship)) {
                continue;
            }

            player.fallDistance = 0.0F;
            if(pending.boarded < 0){
                board(player, ship, pending);
                continue;
            }


            if (ship.hasPilot()) {
                iterator.remove();
                continue;
            }
            // resend the passengers once, the client sometimes doesnt seat the player otherwise
            if(++pending.boarded >= RIDE_RESEND && !pending.resent) {
                player.connection.send(new ClientboundSetPassengersPacket(ship));
                pending.resent= true;
            }
        }
    }

    private static final class Placement implements ITeleporter {

        private final Vec3 position;

        private Placement(Vec3 position) {
            this.position = position;
        }

        @Override
        public PortalInfo getPortalInfo(Entity entity,ServerLevel destination, Function<ServerLevel, PortalInfo> defaultPortalInfo) {
            // exact position, no portal search
            return new PortalInfo(position, Vec3.ZERO, entity.getYRot(), entity.getXRot());
        }

        @Override
        public boolean playTeleportSound(ServerPlayer player, ServerLevel source, ServerLevel destination) {
            return false;
        }
    }
}
