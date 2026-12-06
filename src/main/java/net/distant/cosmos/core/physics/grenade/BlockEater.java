package net.distant.cosmos.core.physics.grenade;

import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

final class BlockEater {

    // one SuctionJob per grenade id, made the first time it starts eating
    // this class is just the map, the real work is in SuctionJob
    private final Map<Integer, SuctionJob> jobs = new ConcurrentHashMap<>();

    void eat(Level level, int grenadeId, Vec3 center, double radius, float strength, float scale, float size) {
        jobs.computeIfAbsent(grenadeId, newGrenadeId -> new SuctionJob(center)).eat(level, center, radius, strength, scale, size);
    }

    void coast(Level level, int grenadeId, Vec3 center, float scale) {
        SuctionJob job = jobs.get(grenadeId);
        if (job != null) job.coast(level, center, scale);
    }

    void finale(Level level, int grenadeId, Vec3 center, int finaleBlockCount) {
        SuctionJob job = jobs.get(grenadeId);
        if (job != null) job.finale(level, center, finaleBlockCount);
    }

    boolean isDrained(int grenadeId) {
        SuctionJob job = jobs.get(grenadeId);
        return job == null || job.isDrained();
    }

    // release() discards any blocks still flying
    void forget(int grenadeId){
        SuctionJob job = jobs.remove(grenadeId);
        if(job != null) job.release();
    }
}