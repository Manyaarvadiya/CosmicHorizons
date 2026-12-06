package net.distant.cosmos.core.physics.charge;

import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

final class ChargeFuse {

    // 60 ticks = 3 seconds. chain delay = what is left when another charge blows up next to it
    private static final int DELAY_TICKS = 60;
    private static final int CHAIN_DELAY_TICKS = 4;

    private final Set<Integer> armedIds = ConcurrentHashMap.newKeySet();
    private final Map<Integer, Integer> burnedTicks = new ConcurrentHashMap<>();


    void arm(int blastChargeEntityId) {
        if (armedIds.add(blastChargeEntityId)) burnedTicks.put(blastChargeEntityId, 0);
    }

    boolean isArmed(int blastChargeEntityId) {
        return armedIds.contains(blastChargeEntityId);
    }

    boolean advance(int blastChargeEntityId) {
        int elapsed = burnedTicks.getOrDefault(blastChargeEntityId, 0) + 1;
        burnedTicks.put(blastChargeEntityId,elapsed);
        return elapsed >= DELAY_TICKS;
    }

    // sets the timer so only CHAIN_DELAY ticks are left, but never makes the fuse longer
    void shorten(int blastChargeEntityId) {
        int remaining = DELAY_TICKS - burnedTicks.getOrDefault(blastChargeEntityId, 0);
        if (remaining > CHAIN_DELAY_TICKS) burnedTicks.put(blastChargeEntityId,DELAY_TICKS - CHAIN_DELAY_TICKS);
    }

    void clear(int blastChargeEntityId) {
        armedIds.remove(blastChargeEntityId);
        burnedTicks.remove(blastChargeEntityId);
    }
}
