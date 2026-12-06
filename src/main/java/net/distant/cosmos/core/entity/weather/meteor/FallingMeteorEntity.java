package net.distant.cosmos.core.entity.weather.meteor;

import net.distant.cosmos.core.network.CosmosNetworkHandler;
import net.distant.cosmos.core.network.weather.meteor.MeteorSpawnPacket;
import net.distant.cosmos.core.registry.CosmosEntities;
import net.distant.cosmos.core.network.weather.meteor.MeteorDespawnPacket;
import net.distant.cosmos.core.network.weather.meteor.MeteorPositionPacket;
import net.distant.cosmos.core.weather.meteor.MeteorType;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.TicketType;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.NetworkHooks;
import net.minecraftforge.network.PacketDistributor;

import java.util.Arrays;
import java.util.Comparator;

// the meteor in the sky - moves in fixed steps and syncs with its own packets instead of the normal entity tracking
// it is never added to the level, CosmosWeatherManager calls fly() every tick, so it doesnt need its chunk to be loaded (or generated) to move
public class FallingMeteorEntity extends Entity {

    // speed starts at ENTRY_SPEED and loses DRAG every step until it hits IMPACT_SPEED
    // distance() below is that ramp summed up so the client can predict where it is
    public static final double ENTRY_SPEED = 3.0;
    public static final double IMPACT_SPEED = 1.9; // speed it slows down to before the ground
    public static final double DRAG = 0.01;

    private static final TicketType<ChunkPos> TICKET = TicketType.create("cosmos_meteor", Comparator.comparingLong(ChunkPos::toLong), 200);
    private static final double LOOKAHEAD = 96.0; // how far ahead the chunks get loaded
    private static final int MAX_AGE = 2400;
    private static final int TICKET_REFRESH = 100;
    private static final double LOW_PART = 0.5;


    private Vec3 origin = Vec3.ZERO; // where it started
    private Vec3 heading = new Vec3(0.0, -1.0, 0.0); // direction it flies in
    private MeteorType type = MeteorType.STONE_METEOR_1;
    private boolean atmosphere; // renders the fire in the trail
    private boolean announced; // if the spawn packet was sent already
    private int ageInTicks;
    private int stepDirection; // how many steps it travelled
    private final long[] held = {Long.MIN_VALUE, Long.MIN_VALUE, Long.MIN_VALUE}; // chunk each ticket was last added for

    public FallingMeteorEntity(EntityType<?> entityType, Level currentLevel) {
        super(entityType, currentLevel);
        noCulling = true;
    }

    public static FallingMeteorEntity create(ServerLevel serverLevel, Vec3 origin, Vec3 heading,
                                             MeteorType type, boolean atmosphere) {
        FallingMeteorEntity meteor = new FallingMeteorEntity(CosmosEntities.FALLING_METEOR.get(), serverLevel);
        meteor.origin  = origin;
        meteor.heading = heading.normalize();
        meteor.type = type;
        meteor.atmosphere = atmosphere;
        meteor.setPos(meteor.origin);
        return meteor;
    }

    public void fly(ServerLevel serverLevel) {
        if (isRemoved()) return;

        if (!announced) {
            broadcast(serverLevel, spawnPacket());
            announced = true;
        }

        if (++ageInTicks > MAX_AGE || getY() <= serverLevel.getMinBuildHeight()) {
            discard();
            return;
        }
        Vec3 segmentEnd = origin.add(heading.scale(distance(stepDirection + 1)));
        boolean low = segmentEnd.y < serverLevel.getMinBuildHeight() + serverLevel.getHeight() * LOW_PART;
        if (ageInTicks % TICKET_REFRESH == 0) Arrays.fill(held, Long.MIN_VALUE);
        // up high there is nothing to hit and the raycast skips unloaded chunks anyway, so no tickets and no waiting, it would only make chunk gen lag
        if (low) {
            keepLoaded(serverLevel, segmentEnd);
            if (!serverLevel.hasChunk(Mth.floor(segmentEnd.x) >> 4, Mth.floor(segmentEnd.z) >> 4)) {
                hold(serverLevel);
                return;
            }
        }
        Vec3 segmentStart = position();
        BlockHitResult hitResult = MeteorImpact.raycast(serverLevel, segmentStart, segmentEnd, this);
        if (hitResult != null) {
            // a landing is the heavy part, if two already happened this tick it just waits one tick
            if (!MeteorImpact.claim(serverLevel)) {
                hold(serverLevel);
                return;
            }
            MeteorImpact.strike(serverLevel, hitResult, type, heading, atmosphere);
            discard();
            return;
        }
        stepDirection++;
        setPos(segmentEnd);
        MeteorEffects.trail(serverLevel, segmentStart, segmentEnd, atmosphere, type.tier);
        // field is called gameTime but this is the step, rename sometime
        broadcast(serverLevel, new MeteorPositionPacket(getId(), segmentEnd.x, segmentEnd.y, segmentEnd.z, stepDirection));
    }

    private void hold(ServerLevel serverLevel) {
        broadcast(serverLevel, new MeteorPositionPacket(getId(), getX(), getY(), getZ(), stepDirection));
    }

    // distance travelled after that many steps - steps can be fractional
    public static double distance(double steps) {
        int whole = (int) Math.floor(steps);
        double low  = travelled(whole);
        return low + (travelled(whole + 1) - low) * (steps - whole);
    }

    private static double travelled(int steps) {
        // steps it takes to slow from entry speed to impact speed
        // before that its an arithmetic series, after that constant speed
        int ramp = (int) Math.round((ENTRY_SPEED - IMPACT_SPEED) / DRAG);
        if (steps <= ramp) return steps*ENTRY_SPEED-DRAG * steps*(steps - 1) / 2.0;
        return ramp * ENTRY_SPEED - DRAG * ramp * (ramp - 1) / 2.0 + (steps-ramp) * IMPACT_SPEED;
    }


    // 0 at the start and 1 at sea level
    public static double progress(double originY, double yValue, int seaLevel){
        double span = Math.max(1.0, originY - seaLevel);
        return Mth.clamp((originY - yValue) / span, 0.0, 1.0);
    }


    private void keepLoaded(ServerLevel serverLevel, Vec3 position) {
        // three tickets along the path, start middle and end of the lookahead
        // it moves 3 blocks a tick so most ticks nothing changed, only add when the chunk is a new one. nothing ticks in these chunks anymore, they only have to be loaded for the raycast, radius 1 is enough
        for (int i = 0; i <= 2; i++) {
            ChunkPos chunk = new ChunkPos(BlockPos.containing(position.add(heading.scale(LOOKAHEAD * i / 2.0))));
            if (chunk.toLong() == held[i]) continue;

            held[i] = chunk.toLong();
            serverLevel.getChunkSource().addRegionTicket(TICKET, chunk, 1, chunk);
        }
    }

    // someone who arrives mid flight gets this from CosmosWeatherManager
    public void announceTo(ServerPlayer player){
        if (announced) CosmosNetworkHandler.INSTANCE.send(PacketDistributor.PLAYER.with(() -> player), spawnPacket());
    }

    @Override
    public void remove(RemovalReason reason) {
        if (level() instanceof ServerLevel level){
            if (announced) broadcast(level, new MeteorDespawnPacket(getId()));
        }
        super.remove(reason);
    }

    private MeteorSpawnPacket spawnPacket() {
        return new MeteorSpawnPacket(getId(),
                origin.x, origin.y, origin.z,
                (float) heading.x, (float) heading.y, (float) heading.z,
                (float) origin.y, type.ordinal(), stepDirection, atmosphere);
    }

    private static void broadcast(ServerLevel serverLevel, Object packet) {
        CosmosNetworkHandler.INSTANCE.send(PacketDistributor.DIMENSION.with(serverLevel::dimension), packet);
    }

    @Override
    protected void defineSynchedData() {}

    @Override
    protected void readAdditionalSaveData(CompoundTag meteorSaveTag) {}

    @Override
    protected void addAdditionalSaveData(CompoundTag meteorSaveTag) {}

    @Override
    public Packet<ClientGamePacketListener> getAddEntityPacket() {
        return NetworkHooks.getEntitySpawningPacket(this);
    }
}
