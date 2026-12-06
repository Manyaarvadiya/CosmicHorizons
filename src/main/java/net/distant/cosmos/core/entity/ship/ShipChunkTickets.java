package net.distant.cosmos.core.entity.ship;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.TicketType;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.phys.Vec3;


import javax.annotation.Nullable;
import java.util.Comparator;

final class ShipChunkTickets {


    private static final TicketType<ChunkPos> SHIP_TICKET =
            TicketType.create("cosmos_ship", Comparator.comparingLong(ChunkPos::toLong), 40);
    private static final int TICKET_RADIUS = 2;
    private static final int TICKET_REFRESH = 5;
    private static final double TICKET_LOOKAHEAD = 30.0D;
    private static final double TICKET_MAX_REACH = 224.0D;

    private int reserveAge;
    private long reserveKey = Long.MIN_VALUE;

    void reserve(ServerLevel currentServerLevel, Vec3 target, @Nullable Vec3 lastPilotPosition){
        long packedChunkKey=ChunkPos.asLong(BlockPos.containing(target));

        reserveAge++;

        if (packedChunkKey == reserveKey && reserveAge < TICKET_REFRESH) {
            return;
        }

        reserveKey = packedChunkKey;
        reserveAge = 0;

        // look ahead 30 ticks of travel so the chunks are there befor we get there, capped or it loads half the world
        Vec3 travel = lastPilotPosition == null ? Vec3.ZERO : target.subtract(lastPilotPosition).scale(TICKET_LOOKAHEAD);

        if (travel.lengthSqr() > TICKET_MAX_REACH*TICKET_MAX_REACH) {
            travel = travel.normalize().scale(TICKET_MAX_REACH);
        }
        addTicket(currentServerLevel, target);
        addTicket(currentServerLevel, target.add(travel.scale(0.5D)));
        addTicket(currentServerLevel, target.add(travel));
    }

    private static void addTicket(ServerLevel currentServerLevel, Vec3 point) {
        ChunkPos chunk=new ChunkPos(BlockPos.containing(point));
        currentServerLevel.getChunkSource().addRegionTicket(SHIP_TICKET, chunk, TICKET_RADIUS, chunk);
    }
}
